package be.maaltijdboxen.orderservice.messaging;

import be.maaltijdboxen.orderservice.service.OrderApplicationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

@Component
public class OrderEventListener {

    private static final Logger log = LoggerFactory.getLogger(OrderEventListener.class);

    private final JsonMapper jsonMapper;
    private final OrderApplicationService orders;

    public OrderEventListener(JsonMapper jsonMapper, OrderApplicationService orders) {
        this.jsonMapper = jsonMapper;
        this.orders = orders;
    }

    @RabbitListener(queues = MessagingNames.QUEUE_DELIVERY_STATUS_CHANGED)
    public void onDeliveryStatusChanged(byte[] payload) {
        JsonNode root = jsonMapper.readTree(new String(payload, StandardCharsets.UTF_8));
        UUID eventId = UUID.fromString(root.path("eventId").asString());
        JsonNode data = root.get("data");
        if (data == null || !data.isObject()) {
            data = root;
        }
        UUID orderId = UUID.fromString(data.path("orderId").asString());
        String status = data.path("status").asString();
        String changedAtRaw = data.path("changedAt").asString(null);
        Instant changedAt = changedAtRaw == null || changedAtRaw.isBlank() ? Instant.now() : Instant.parse(changedAtRaw);
        orders.handleDeliveryStatusChanged(eventId, orderId, status, changedAt);
        log.info("Leverstatus {} verwerkt voor orderId={} eventId={}", status, orderId, eventId);
    }
}
