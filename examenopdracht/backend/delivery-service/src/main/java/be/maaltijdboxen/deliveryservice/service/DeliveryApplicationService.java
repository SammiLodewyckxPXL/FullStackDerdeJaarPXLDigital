package be.maaltijdboxen.deliveryservice.service;

import be.maaltijdboxen.deliveryservice.api.ApiException;
import be.maaltijdboxen.deliveryservice.api.DeliveryDtos;
import be.maaltijdboxen.deliveryservice.api.DeliveryDtos.AllowedStatusTarget;
import be.maaltijdboxen.deliveryservice.api.DeliveryDtos.DeliveryRunResponse;
import be.maaltijdboxen.deliveryservice.api.DeliveryDtos.DeliverySlotResponse;
import be.maaltijdboxen.deliveryservice.api.DeliveryDtos.DeliveryStopResponse;
import be.maaltijdboxen.deliveryservice.api.DeliveryDtos.SlotAvailabilityResponse;
import be.maaltijdboxen.deliveryservice.domain.DeliveryAddress;
import be.maaltijdboxen.deliveryservice.domain.DeliveryRun;
import be.maaltijdboxen.deliveryservice.domain.DeliveryRunStatus;
import be.maaltijdboxen.deliveryservice.domain.DeliverySlot;
import be.maaltijdboxen.deliveryservice.domain.DeliveryStop;
import be.maaltijdboxen.deliveryservice.domain.DeliveryStopStatus;
import be.maaltijdboxen.deliveryservice.domain.ProcessedEvent;
import be.maaltijdboxen.deliveryservice.messaging.MessagingNames;
import be.maaltijdboxen.deliveryservice.repo.DeliveryRunRepository;
import be.maaltijdboxen.deliveryservice.repo.DeliverySlotRepository;
import be.maaltijdboxen.deliveryservice.repo.DeliveryStopRepository;
import be.maaltijdboxen.deliveryservice.repo.ProcessedEventRepository;
import io.micrometer.tracing.Tracer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional
public class DeliveryApplicationService {

    private static final Logger log = LoggerFactory.getLogger(DeliveryApplicationService.class);

    private final DeliverySlotRepository slots;
    private final DeliveryRunRepository runs;
    private final DeliveryStopRepository stops;
    private final ProcessedEventRepository processedEvents;
    private final RabbitTemplate rabbitTemplate;
    private final JsonMapper jsonMapper;
    private final ObjectProvider<Tracer> tracer;
    private final UUID defaultDriverId;

    public DeliveryApplicationService(DeliverySlotRepository slots,
                                      DeliveryRunRepository runs,
                                      DeliveryStopRepository stops,
                                      ProcessedEventRepository processedEvents,
                                      RabbitTemplate rabbitTemplate,
                                      JsonMapper jsonMapper,
                                      ObjectProvider<Tracer> tracer,
                                      @Value("${delivery.default-driver-id}") UUID defaultDriverId) {
        this.slots = slots;
        this.runs = runs;
        this.stops = stops;
        this.processedEvents = processedEvents;
        this.rabbitTemplate = rabbitTemplate;
        this.jsonMapper = jsonMapper;
        this.tracer = tracer;
        this.defaultDriverId = defaultDriverId;
    }

    @Transactional(readOnly = true)
    public List<DeliverySlotResponse> availableSlots(String postalCode, LocalDate date) {
        if (postalCode == null || postalCode.isBlank() || date == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Postcode en datum zijn verplicht.");
        }
        String normalizedPostalCode = postalCode.trim();
        return slots.findByDeliveryDateOrderByStartsAtAsc(date).stream()
                .filter(slot -> slot.getPostalCodes().contains(normalizedPostalCode))
                .map(slot -> new DeliverySlotResponse(
                        slot.getId(),
                        slot.getDeliveryDate(),
                        slot.getStartsAt(),
                        slot.getEndsAt(),
                        availableCapacity(slot)))
                .filter(response -> response.availableCapacity() > 0)
                .toList();
    }

    @Transactional(readOnly = true)
    public SlotAvailabilityResponse checkAvailability(UUID slotId, String postalCode) {
        DeliverySlot slot = slots.findById(slotId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Leverslot niet gevonden."));
        boolean available = slot.getPostalCodes().contains(postalCode.trim()) && availableCapacity(slot) > 0;
        return new SlotAvailabilityResponse(available);
    }

    @Transactional(readOnly = true)
    public List<DeliveryRunResponse> runsForDriver(UUID driverId) {
        return runs.findDistinctByDriverIdWithStops(driverId).stream()
                .map(run -> new DeliveryRunResponse(
                        run.getId(),
                        run.getDeliverySlotId(),
                        run.getDriverId(),
                        run.getStops().stream().map(this::toStopResponse).toList()))
                .toList();
    }

    public DeliveryStopResponse updateStopStatus(UUID stopId, UUID driverId, AllowedStatusTarget targetStatus) {
        DeliveryStop stop = stops.findDetailedById(stopId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Leverstop niet gevonden."));

        DeliveryRun run = stop.getDeliveryRun();
        if (!run.getDriverId().equals(driverId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Deze leverstop hoort niet bij jouw leverronde.");
        }

        DeliveryStopStatus nextStatus = switch (targetStatus) {
            case IN_DELIVERY -> {
                if (stop.getStatus() != DeliveryStopStatus.PLANNED) {
                    throw new ApiException(HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION",
                            "Alleen een geplande stop kan op IN_DELIVERY gezet worden.");
                }
                yield DeliveryStopStatus.IN_DELIVERY;
            }
            case DELIVERED -> {
                if (stop.getStatus() != DeliveryStopStatus.IN_DELIVERY) {
                    throw new ApiException(HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION",
                            "Alleen een stop die onderweg is kan op DELIVERED gezet worden.");
                }
                yield DeliveryStopStatus.DELIVERED;
            }
        };

        stop.setStatus(nextStatus);
        updateRunStatus(run);

        Instant now = Instant.now();
        String payload = buildStatusChangedEvent(stop, run.getDriverId(), nextStatus, now);
        publishStatusChangedAfterCommit(payload);

        return toStopResponse(stop);
    }

    public void scheduleStop(UUID eventId, UUID orderId, UUID customerId, UUID deliverySlotId, DeliveryAddress address) {
        if (claim(eventId)) {
            return;
        }
        if (stops.findByOrderId(orderId).isPresent()) {
            return;
        }
        DeliverySlot slot = slots.lockById(deliverySlotId).orElse(null);
        if (slot == null) {
            log.warn("Kan stop niet inplannen: onbekend leverslot {} voor order {}", deliverySlotId, orderId);
            return;
        }
        if (availableCapacity(slot) <= 0) {
            log.warn("Kan stop niet inplannen: leverslot {} is vol voor order {}", deliverySlotId, orderId);
            return;
        }
        DeliveryRun run = runs.findFirstByDeliverySlotId(deliverySlotId)
                .orElseGet(() -> runs.save(new DeliveryRun(UUID.randomUUID(), deliverySlotId, defaultDriverId)));

        int nextPosition = run.getStops().size() + 1;
        DeliveryStop stop = new DeliveryStop(UUID.randomUUID(), orderId, customerId, address, nextPosition);
        run.addStop(stop);
        runs.save(run);
    }

    public void cancelStop(UUID eventId, UUID orderId) {
        if (claim(eventId)) {
            return;
        }
        stops.findByOrderId(orderId).ifPresent(stop -> {
            if (stop.getStatus() == DeliveryStopStatus.PLANNED) {
                stop.setStatus(DeliveryStopStatus.CANCELLED);
                updateRunStatus(stop.getDeliveryRun());
            }
        });
    }

    private void updateRunStatus(DeliveryRun run) {
        List<DeliveryStop> activeStops = run.getStops().stream()
                .filter(s -> s.getStatus() != DeliveryStopStatus.CANCELLED)
                .toList();
        if (activeStops.isEmpty()) {
            run.setStatus(DeliveryRunStatus.COMPLETED);
        } else if (activeStops.stream().allMatch(s -> s.getStatus() == DeliveryStopStatus.DELIVERED)) {
            run.setStatus(DeliveryRunStatus.COMPLETED);
        } else if (activeStops.stream().anyMatch(s ->
                s.getStatus() == DeliveryStopStatus.IN_DELIVERY || s.getStatus() == DeliveryStopStatus.DELIVERED)) {
            run.setStatus(DeliveryRunStatus.IN_PROGRESS);
        } else {
            run.setStatus(DeliveryRunStatus.PLANNED);
        }
    }

    private int availableCapacity(DeliverySlot slot) {
        long activeCount = stops.countByDeliveryRun_DeliverySlotIdAndStatusNot(slot.getId(), DeliveryStopStatus.CANCELLED);
        return Math.max(0, slot.getCapacity() - (int) activeCount);
    }

    private String buildStatusChangedEvent(DeliveryStop stop, UUID driverId, DeliveryStopStatus status, Instant changedAt) {
        UUID eventId = UUID.randomUUID();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("orderId", stop.getOrderId());
        data.put("deliveryStopId", stop.getId());
        data.put("customerId", stop.getCustomerId());
        data.put("driverId", driverId);
        data.put("status", status.name());
        data.put("changedAt", changedAt);

        Map<String, Object> envelope = new LinkedHashMap<>();
        envelope.put("eventId", eventId);
        envelope.put("eventType", MessagingNames.ROUTING_DELIVERY_STATUS_CHANGED);
        envelope.put("occurredAt", changedAt);
        envelope.put("traceId", traceId());
        envelope.put("data", data);
        return jsonMapper.writeValueAsString(envelope);
    }

    private void publishStatusChangedAfterCommit(String payload) {
        Runnable send = () -> {
            try {
                Message message = MessageBuilder
                        .withBody(payload.getBytes(StandardCharsets.UTF_8))
                        .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                        .build();
                rabbitTemplate.send(MessagingNames.EXCHANGE, MessagingNames.ROUTING_DELIVERY_STATUS_CHANGED, message);
            } catch (RuntimeException ex) {
                log.warn("Kan delivery.status.changed event niet naar RabbitMQ sturen: {}", ex.getMessage());
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send.run();
                }
            });
        } else {
            send.run();
        }
    }

    private boolean claim(UUID eventId) {
        if (processedEvents.existsById(eventId)) {
            return true;
        }
        try {
            processedEvents.saveAndFlush(new ProcessedEvent(eventId, Instant.now()));
            return false;
        } catch (DataIntegrityViolationException ex) {
            return true;
        }
    }

    private DeliveryStopResponse toStopResponse(DeliveryStop stop) {
        DeliveryAddress addr = stop.getDeliveryAddress();
        return new DeliveryStopResponse(
                stop.getId(),
                stop.getOrderId(),
                stop.getCustomerId(),
                new DeliveryDtos.DeliveryAddress(
                        addr.getRecipientName(),
                        addr.getStreet(),
                        addr.getHouseNumber(),
                        addr.getPostalCode(),
                        addr.getCity()),
                stop.getPosition(),
                stop.getStatus());
    }

    private String traceId() {
        Tracer current = tracer.getIfAvailable();
        if (current == null || current.currentSpan() == null) {
            return null;
        }
        return current.currentSpan().context().traceId();
    }
}
