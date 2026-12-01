package be.maaltijdboxen.notificationservice.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class NotificationEventListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationEventListener.class);

    private final JsonMapper jsonMapper;

    public NotificationEventListener(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @RabbitListener(queues = MessagingNames.QUEUE_ORDER_CONFIRMED)
    public void onOrderConfirmed(byte[] payload) {
        try {
            JsonNode root = jsonMapper.readTree(new String(payload, StandardCharsets.UTF_8));
            OrderConfirmedEvent confirmed = jsonMapper.treeToValue(eventData(root), OrderConfirmedEvent.class);
            log.info("Notificatie ORDER_CONFIRMED | orderId={} klant={} personen={} leverslot={} adres={} gerechten={} | eventId={} traceId={} tijd={}",
                    confirmed.orderId(), confirmed.customerId(), confirmed.personCount(),
                    confirmed.deliverySlotId(), confirmed.deliveryAddress(), formatLines(confirmed.orderLines()),
                    confirmed.eventId(), confirmed.traceId(), confirmed.occurredAt());
        } catch (JacksonException exception) {
            log.error("Kan order.confirmed-event niet verwerken voor notificatie: {}", exception.getMessage(), exception);
        }
    }

    @RabbitListener(queues = MessagingNames.QUEUE_ORDER_CANCELLED)
    public void onOrderCancelled(byte[] payload) {
        try {
            JsonNode root = jsonMapper.readTree(new String(payload, StandardCharsets.UTF_8));
            OrderCancelledEvent cancelled = jsonMapper.treeToValue(eventData(root), OrderCancelledEvent.class);
            log.info("Notificatie ORDER_CANCELLED | orderId={} klant={} leverslot={} | eventId={} traceId={} tijd={}",
                    cancelled.orderId(), cancelled.customerId(), cancelled.deliverySlotId(),
                    cancelled.eventId(), cancelled.traceId(), cancelled.occurredAt());
        } catch (JacksonException exception) {
            log.error("Kan order.cancelled-event niet verwerken voor notificatie: {}", exception.getMessage(), exception);
        }
    }

    @RabbitListener(queues = MessagingNames.QUEUE_DELIVERY_STATUS_CHANGED)
    public void onDeliveryStatusChanged(byte[] payload) {
        try {
            JsonNode root = jsonMapper.readTree(new String(payload, StandardCharsets.UTF_8));
            DeliveryStatusChangedEvent event = jsonMapper.treeToValue(eventData(root), DeliveryStatusChangedEvent.class);
            log.info("Notificatie DELIVERY_STATUS_CHANGED | stopId={} orderId={} klant={} status={} | eventId={} traceId={} tijd={}",
                    event.deliveryStopId(), event.orderId(), event.customerId(), event.status(),
                    event.eventId(), event.traceId(), event.occurredAt());
        } catch (JacksonException exception) {
            log.error("Kan delivery.status.changed-event niet verwerken voor notificatie: {}", exception.getMessage(), exception);
        }
    }

    private JsonNode eventData(JsonNode root) {
        JsonNode data = root.get("data");
        if (data == null || !data.isObject()) {
            return root;
        }
        ObjectNode merged = jsonMapper.createObjectNode();
        merged.setAll((ObjectNode) data);
        copyIfPresent(root, merged, "eventId");
        copyIfPresent(root, merged, "occurredAt");
        copyIfPresent(root, merged, "traceId");
        return merged;
    }

    private void copyIfPresent(JsonNode source, ObjectNode target, String field) {
        if (!target.has(field) && source.has(field) && !source.get(field).isNull()) {
            target.set(field, source.get(field));
        }
    }

    private String formatLines(List<?> lines) {
        if (lines == null || lines.isEmpty()) {
            return "-";
        }
        return lines.stream().map(String::valueOf).collect(Collectors.joining(", "));
    }
}
