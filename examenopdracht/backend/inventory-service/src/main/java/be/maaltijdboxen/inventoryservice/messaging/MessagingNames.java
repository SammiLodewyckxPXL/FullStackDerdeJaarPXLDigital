package be.maaltijdboxen.inventoryservice.messaging;

public final class MessagingNames {

    public static final String EXCHANGE = "mealbox.events";

    public static final String QUEUE_ORDER_CONFIRMED = "inventory.order-confirmed";
    public static final String QUEUE_ORDER_CANCELLED = "inventory.order-cancelled";
    public static final String QUEUE_DELIVERY_STATUS_CHANGED = "inventory.delivery-status-changed";

    public static final String ROUTING_ORDER_CONFIRMED = "order.confirmed";
    public static final String ROUTING_ORDER_CANCELLED = "order.cancelled";
    public static final String ROUTING_DELIVERY_STATUS_CHANGED = "delivery.status.changed";

    private MessagingNames() {
    }
}
