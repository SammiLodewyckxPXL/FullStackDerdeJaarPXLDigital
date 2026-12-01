package be.maaltijdboxen.notificationservice.messaging;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderConfirmedEvent(
        UUID eventId,
        String traceId,
        UUID orderId,
        UUID customerId,
        int personCount,
        UUID deliverySlotId,
        Object deliveryAddress,
        List<?> orderLines,
        Instant occurredAt) {
}
