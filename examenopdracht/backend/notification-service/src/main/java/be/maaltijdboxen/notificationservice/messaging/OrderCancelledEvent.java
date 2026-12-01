package be.maaltijdboxen.notificationservice.messaging;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderCancelledEvent(
        UUID eventId,
        String traceId,
        UUID orderId,
        UUID customerId,
        UUID deliverySlotId,
        Instant cancelledAt,
        Instant occurredAt) {
}
