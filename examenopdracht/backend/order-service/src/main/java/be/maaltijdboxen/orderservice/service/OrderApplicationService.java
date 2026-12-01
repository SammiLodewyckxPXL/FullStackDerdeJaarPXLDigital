package be.maaltijdboxen.orderservice.service;

import be.maaltijdboxen.orderservice.api.ApiException;
import be.maaltijdboxen.orderservice.api.OrderDtos;
import be.maaltijdboxen.orderservice.api.OrderDtos.OrderCreate;
import be.maaltijdboxen.orderservice.api.OrderDtos.OrderResponse;
import be.maaltijdboxen.orderservice.client.DeliveryClient;
import be.maaltijdboxen.orderservice.client.DeliveryClient.SlotAvailabilityRequest;
import be.maaltijdboxen.orderservice.client.DeliveryClient.SlotAvailabilityResponse;
import be.maaltijdboxen.orderservice.client.InventoryClient;
import be.maaltijdboxen.orderservice.client.InventoryClient.Requirement;
import be.maaltijdboxen.orderservice.client.InventoryClient.StockCheckRequest;
import be.maaltijdboxen.orderservice.client.InventoryClient.StockCheckResponse;
import be.maaltijdboxen.orderservice.client.RecipeClient;
import be.maaltijdboxen.orderservice.client.RecipeClient.RecipeDetails;
import be.maaltijdboxen.orderservice.client.RecipeClient.RecipeIngredientDetails;
import be.maaltijdboxen.orderservice.domain.DeliveryAddress;
import be.maaltijdboxen.orderservice.domain.Order;
import be.maaltijdboxen.orderservice.domain.OrderLine;
import be.maaltijdboxen.orderservice.domain.OrderStatus;
import be.maaltijdboxen.orderservice.domain.OutboxEvent;
import be.maaltijdboxen.orderservice.domain.ProcessedEvent;
import be.maaltijdboxen.orderservice.messaging.MessagingNames;
import be.maaltijdboxen.orderservice.messaging.OutboxPublisher;
import be.maaltijdboxen.orderservice.repo.OrderRepository;
import be.maaltijdboxen.orderservice.repo.OutboxEventRepository;
import be.maaltijdboxen.orderservice.repo.ProcessedEventRepository;
import io.micrometer.tracing.Tracer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class OrderApplicationService {

    private static final Logger log = LoggerFactory.getLogger(OrderApplicationService.class);

    private final OrderRepository orders;
    private final OutboxEventRepository outboxEvents;
    private final ProcessedEventRepository processedEvents;
    private final RecipeClient recipeClient;
    private final InventoryClient inventoryClient;
    private final DeliveryClient deliveryClient;
    private final OutboxPublisher outboxPublisher;
    private final JsonMapper jsonMapper;
    private final ObjectProvider<Tracer> tracer;

    public OrderApplicationService(OrderRepository orders,
                                   OutboxEventRepository outboxEvents,
                                   ProcessedEventRepository processedEvents,
                                   RecipeClient recipeClient,
                                   InventoryClient inventoryClient,
                                   DeliveryClient deliveryClient,
                                   OutboxPublisher outboxPublisher,
                                   JsonMapper jsonMapper,
                                   ObjectProvider<Tracer> tracer) {
        this.orders = orders;
        this.outboxEvents = outboxEvents;
        this.processedEvents = processedEvents;
        this.recipeClient = recipeClient;
        this.inventoryClient = inventoryClient;
        this.deliveryClient = deliveryClient;
        this.outboxPublisher = outboxPublisher;
        this.jsonMapper = jsonMapper;
        this.tracer = tracer;
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> list(UUID customerId) {
        return orders.findAllByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse detail(UUID id, UUID customerId) {
        Order order = orders.findByIdAndCustomerId(id, customerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Bestelling niet gevonden."));
        return toResponse(order);
    }

    public OrderResponse create(UUID customerId, OrderCreate request) {
        validateUniqueRecipes(request.recipeIds());

        List<RecipeDetails> selectedRecipes = new ArrayList<>(request.recipeIds().size());
        for (UUID recipeId : request.recipeIds()) {
            selectedRecipes.add(recipeClient.getRecipe(recipeId));
        }

        List<Requirement> requirements = aggregateRequirements(selectedRecipes, request.personCount());
        StockCheckResponse stockCheck = inventoryClient.check(new StockCheckRequest(requirements));
        if (!stockCheck.available()) {
            List<Map<String, Object>> details = stockCheck.shortages() == null ? List.of()
                    : stockCheck.shortages().stream()
                    .map(shortage -> Map.<String, Object>of(
                            "ingredientId", shortage.ingredientId().toString(),
                            "requested", shortage.requested(),
                            "available", shortage.available(),
                            "unit", shortage.unit()))
                    .toList();
            throw new ApiException(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK",
                    "Een of meer ingrediënten zijn niet beschikbaar.", details);
        }

        SlotAvailabilityResponse slotCheck = deliveryClient.checkAvailability(
                request.deliverySlotId(),
                new SlotAvailabilityRequest(request.deliveryAddress().postalCode().trim()));
        if (!slotCheck.available()) {
            throw new ApiException(HttpStatus.CONFLICT, "DELIVERY_SLOT_FULL",
                    "Het gekozen leverslot heeft geen capaciteit meer of bedient dit postcodegebied niet.");
        }

        Instant now = Instant.now();
        Order order = new Order(
                UUID.randomUUID(),
                customerId,
                OrderStatus.CONFIRMED,
                request.personCount(),
                request.deliverySlotId(),
                toEntityAddress(request.deliveryAddress()),
                now,
                now);

        for (RecipeDetails recipe : selectedRecipes) {
            order.addLine(new OrderLine(UUID.randomUUID(), recipe.id(), recipe.name(), recipe.servings()));
        }
        orders.save(order);

        writeConfirmedOutbox(order, requirements, now);
        publishAfterCommit();

        return toResponse(order);
    }

    public OrderResponse cancel(UUID id, UUID customerId) {
        Order order = orders.findByIdAndCustomerId(id, customerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Bestelling niet gevonden."));
        if (order.getStatus() == OrderStatus.IN_DELIVERY
                || order.getStatus() == OrderStatus.DELIVERED
                || order.getStatus() == OrderStatus.CANCELLED) {
            throw new ApiException(HttpStatus.CONFLICT, "CANCELLATION_NOT_ALLOWED",
                    "Deze bestelling kan niet meer geannuleerd worden.");
        }

        Instant now = Instant.now();
        order.setStatus(OrderStatus.CANCELLED);
        order.setUpdatedAt(now);

        writeCancelledOutbox(order, now);
        publishAfterCommit();

        return toResponse(order);
    }

    public void handleDeliveryStatusChanged(UUID eventId, UUID orderId, String status, Instant changedAt) {
        if (claim(eventId)) {
            return;
        }
        Order order = orders.findById(orderId).orElse(null);
        if (order == null) {
            log.warn("Leveringsstatus-event ontvangen voor onbekende bestelling {}", orderId);
            return;
        }
        if ("IN_DELIVERY".equals(status) && order.getStatus() == OrderStatus.CONFIRMED) {
            order.setStatus(OrderStatus.IN_DELIVERY);
            order.setUpdatedAt(changedAt);
        } else if ("DELIVERED".equals(status)
                && (order.getStatus() == OrderStatus.CONFIRMED || order.getStatus() == OrderStatus.IN_DELIVERY)) {
            order.setStatus(OrderStatus.DELIVERED);
            order.setUpdatedAt(changedAt);
        }
    }

    private void validateUniqueRecipes(List<UUID> recipeIds) {
        Set<UUID> seen = new HashSet<>(recipeIds.size());
        for (UUID recipeId : recipeIds) {
            if (!seen.add(recipeId)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                        "De lijst met recepten mag geen dubbele IDs bevatten.");
            }
        }
    }

    private List<Requirement> aggregateRequirements(List<RecipeDetails> selectedRecipes, int personCount) {
        Map<String, Requirement> aggregated = new LinkedHashMap<>();
        BigDecimal requestedPersons = BigDecimal.valueOf(personCount);

        for (RecipeDetails recipe : selectedRecipes) {
            if (recipe.ingredients() == null) {
                continue;
            }
            BigDecimal baseServings = BigDecimal.valueOf(Math.max(1, recipe.servings()));
            for (RecipeIngredientDetails ingredient : recipe.ingredients()) {
                BigDecimal scaled = ingredient.quantity()
                        .multiply(requestedPersons)
                        .divide(baseServings, 3, RoundingMode.HALF_UP)
                        .stripTrailingZeros();
                if (scaled.scale() < 0) {
                    scaled = scaled.setScale(0);
                }
                String key = ingredient.ingredientId() + "|" + ingredient.unit();
                Requirement existing = aggregated.get(key);
                if (existing == null) {
                    aggregated.put(key, new Requirement(
                            ingredient.ingredientId(),
                            scaled,
                            ingredient.unit(),
                            ingredient.name()));
                } else {
                    aggregated.put(key, new Requirement(
                            existing.ingredientId(),
                            existing.quantity().add(scaled),
                            existing.unit(),
                            existing.name()));
                }
            }
        }
        return List.copyOf(aggregated.values());
    }

    private void writeConfirmedOutbox(Order order, List<Requirement> requirements, Instant occurredAt) {
        List<Map<String, Object>> linePayloads = order.getOrderLines().stream()
                .map(line -> Map.<String, Object>of(
                        "recipeId", line.getRecipeId(),
                        "recipeName", line.getRecipeName(),
                        "recipeServings", line.getRecipeServings()))
                .toList();

        List<Map<String, Object>> requirementPayloads = requirements.stream()
                .map(req -> Map.<String, Object>of(
                        "ingredientId", req.ingredientId(),
                        "name", req.name() == null ? "Onbekend" : req.name(),
                        "quantity", req.quantity(),
                        "unit", req.unit()))
                .toList();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("orderId", order.getId());
        data.put("customerId", order.getCustomerId());
        data.put("personCount", order.getPersonCount());
        data.put("deliverySlotId", order.getDeliverySlotId());
        data.put("deliveryAddress", toDtoAddress(order.getDeliveryAddress()));
        data.put("orderLines", linePayloads);
        data.put("ingredientRequirements", requirementPayloads);

        saveOutbox(MessagingNames.ROUTING_ORDER_CONFIRMED, occurredAt, data);
    }

    private void writeCancelledOutbox(Order order, Instant cancelledAt) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("orderId", order.getId());
        data.put("customerId", order.getCustomerId());
        data.put("deliverySlotId", order.getDeliverySlotId());
        data.put("cancelledAt", cancelledAt);

        saveOutbox(MessagingNames.ROUTING_ORDER_CANCELLED, cancelledAt, data);
    }

    private void saveOutbox(String eventType, Instant occurredAt, Map<String, Object> data) {
        UUID eventId = UUID.randomUUID();
        Map<String, Object> envelope = new LinkedHashMap<>();
        envelope.put("eventId", eventId);
        envelope.put("eventType", eventType);
        envelope.put("occurredAt", occurredAt);
        envelope.put("traceId", traceId());
        envelope.put("data", data);

        String payload = jsonMapper.writeValueAsString(envelope);
        outboxEvents.save(new OutboxEvent(eventId, eventType, payload, occurredAt));
    }

    private void publishAfterCommit() {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    outboxPublisher.publishPending();
                } catch (RuntimeException ex) {
                    log.warn("Directe outbox-publicatie na commit overgeslagen: {}", ex.getMessage());
                }
            }
        });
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

    private DeliveryAddress toEntityAddress(OrderDtos.DeliveryAddress address) {
        return new DeliveryAddress(
                address.recipientName().trim(),
                address.street().trim(),
                address.houseNumber().trim(),
                address.postalCode().trim(),
                address.city().trim());
    }

    private OrderDtos.DeliveryAddress toDtoAddress(DeliveryAddress address) {
        return new OrderDtos.DeliveryAddress(
                address.getRecipientName(),
                address.getStreet(),
                address.getHouseNumber(),
                address.getPostalCode(),
                address.getCity());
    }

    private OrderResponse toResponse(Order order) {
        List<OrderDtos.OrderLine> lines = order.getOrderLines().stream()
                .map(line -> new OrderDtos.OrderLine(line.getRecipeId(), line.getRecipeName(), line.getRecipeServings()))
                .toList();
        return new OrderResponse(
                order.getId(),
                order.getCustomerId(),
                order.getStatus(),
                lines,
                order.getPersonCount(),
                order.getDeliverySlotId(),
                toDtoAddress(order.getDeliveryAddress()),
                order.getCreatedAt(),
                order.getUpdatedAt());
    }

    private String traceId() {
        Tracer current = tracer.getIfAvailable();
        if (current == null || current.currentSpan() == null) {
            return null;
        }
        return current.currentSpan().context().traceId();
    }
}
