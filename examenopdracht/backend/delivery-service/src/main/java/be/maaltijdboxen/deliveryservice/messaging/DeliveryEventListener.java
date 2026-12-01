package be.maaltijdboxen.deliveryservice.messaging;

import be.maaltijdboxen.deliveryservice.domain.DeliveryAddress;
import be.maaltijdboxen.deliveryservice.service.DeliveryApplicationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Component
public class DeliveryEventListener {

    private static final Logger log = LoggerFactory.getLogger(DeliveryEventListener.class);

    private final JsonMapper jsonMapper;
    private final DeliveryApplicationService deliveries;

    public DeliveryEventListener(JsonMapper jsonMapper, DeliveryApplicationService deliveries) {
        this.jsonMapper = jsonMapper;
        this.deliveries = deliveries;
    }

    @RabbitListener(queues = MessagingNames.QUEUE_ORDER_CONFIRMED)
    public void onOrderConfirmed(byte[] payload) {
        JsonNode root = jsonMapper.readTree(new String(payload, StandardCharsets.UTF_8));
        UUID eventId = UUID.fromString(root.path("eventId").asString());
        JsonNode data = dataNode(root);
        UUID orderId = UUID.fromString(data.path("orderId").asString());
        UUID customerId = UUID.fromString(data.path("customerId").asString());
        UUID deliverySlotId = UUID.fromString(data.path("deliverySlotId").asString());
        JsonNode addr = data.path("deliveryAddress");
        DeliveryAddress address = new DeliveryAddress(
                addr.path("recipientName").asString(),
                addr.path("street").asString(),
                addr.path("houseNumber").asString(),
                addr.path("postalCode").asString(),
                addr.path("city").asString());
        deliveries.scheduleStop(eventId, orderId, customerId, deliverySlotId, address);
        log.info("Leverstop ingepland voor orderId={} eventId={}", orderId, eventId);
    }

    @RabbitListener(queues = MessagingNames.QUEUE_ORDER_CANCELLED)
    public void onOrderCancelled(byte[] payload) {
        JsonNode root = jsonMapper.readTree(new String(payload, StandardCharsets.UTF_8));
        UUID eventId = UUID.fromString(root.path("eventId").asString());
        JsonNode data = dataNode(root);
        UUID orderId = UUID.fromString(data.path("orderId").asString());
        deliveries.cancelStop(eventId, orderId);
        log.info("Leverstop geannuleerd voor orderId={} eventId={}", orderId, eventId);
    }

    private JsonNode dataNode(JsonNode root) {
        JsonNode data = root.get("data");
        return data != null && data.isObject() ? data : root;
    }
}
