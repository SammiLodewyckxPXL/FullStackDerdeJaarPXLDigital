package be.maaltijdboxen.inventoryservice.messaging;

import be.maaltijdboxen.inventoryservice.api.InventoryDtos.Requirement;
import be.maaltijdboxen.inventoryservice.domain.Unit;
import be.maaltijdboxen.inventoryservice.service.InventoryApplicationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
public class InventoryEventListener {

    private static final Logger log = LoggerFactory.getLogger(InventoryEventListener.class);

    private final JsonMapper jsonMapper;
    private final InventoryApplicationService inventory;

    public InventoryEventListener(JsonMapper jsonMapper, InventoryApplicationService inventory) {
        this.jsonMapper = jsonMapper;
        this.inventory = inventory;
    }

    @RabbitListener(queues = MessagingNames.QUEUE_ORDER_CONFIRMED)
    public void onOrderConfirmed(byte[] payload) {
        JsonNode root = read(payload);
        UUID eventId = UUID.fromString(root.path("eventId").asString());
        JsonNode data = dataNode(root);
        UUID orderId = UUID.fromString(data.path("orderId").asString());
        List<Requirement> requirements = new ArrayList<>();
        for (JsonNode req : data.path("ingredientRequirements")) {
            requirements.add(new Requirement(
                    UUID.fromString(req.path("ingredientId").asString()),
                    new BigDecimal(req.path("quantity").asString()),
                    Unit.valueOf(req.path("unit").asString()),
                    req.path("name").asString(null)));
        }
        inventory.reserve(eventId, orderId, requirements);
        log.info("Voorraad gereserveerd voor orderId={} eventId={}", orderId, eventId);
    }

    @RabbitListener(queues = MessagingNames.QUEUE_ORDER_CANCELLED)
    public void onOrderCancelled(byte[] payload) {
        JsonNode root = read(payload);
        UUID eventId = UUID.fromString(root.path("eventId").asString());
        JsonNode data = dataNode(root);
        UUID orderId = UUID.fromString(data.path("orderId").asString());
        inventory.release(eventId, orderId);
        log.info("Voorraadreservatie vrijgegeven voor orderId={} eventId={}", orderId, eventId);
    }

    @RabbitListener(queues = MessagingNames.QUEUE_DELIVERY_STATUS_CHANGED)
    public void onDeliveryStatusChanged(byte[] payload) {
        JsonNode root = read(payload);
        UUID eventId = UUID.fromString(root.path("eventId").asString());
        JsonNode data = dataNode(root);
        UUID orderId = UUID.fromString(data.path("orderId").asString());
        String status = data.path("status").asString("");
        if ("DELIVERED".equals(status)) {
            inventory.consume(eventId, orderId);
            log.info("Voorraadreservatie afgeboekt bij levering voor orderId={} eventId={}", orderId, eventId);
        }
    }

    private JsonNode read(byte[] payload) {
        return jsonMapper.readTree(new String(payload, StandardCharsets.UTF_8));
    }

    private JsonNode dataNode(JsonNode root) {
        JsonNode data = root.get("data");
        return data != null && data.isObject() ? data : root;
    }
}
