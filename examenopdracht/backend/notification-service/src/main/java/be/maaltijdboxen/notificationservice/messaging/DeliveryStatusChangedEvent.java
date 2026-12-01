package be.maaltijdboxen.notificationservice.messaging;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DeliveryStatusChangedEvent(
        UUID eventId,
        String traceId,
        UUID deliveryStopId,
        UUID orderId,
        UUID customerId,
        UUID driverId,
        String status,
        Instant changedAt,
        Instant occurredAt) {
}
