package be.maaltijdboxen.deliveryservice.api;

import be.maaltijdboxen.deliveryservice.domain.DeliveryStopStatus;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public final class DeliveryDtos {

    private DeliveryDtos() {
    }

    public record DeliveryAddress(
            String recipientName,
            String street,
            String houseNumber,
            String postalCode,
            String city
    ) {
    }

    public record DeliverySlotResponse(
            UUID id,
            LocalDate date,
            @JsonFormat(pattern = "HH:mm") LocalTime startsAt,
            @JsonFormat(pattern = "HH:mm") LocalTime endsAt,
            int availableCapacity
    ) {
    }

    public record DeliveryStopResponse(
            UUID id,
            UUID orderId,
            UUID customerId,
            DeliveryAddress deliveryAddress,
            int position,
            DeliveryStopStatus status
    ) {
    }

    public record DeliveryRunResponse(
            UUID id,
            UUID deliverySlotId,
            UUID driverId,
            List<DeliveryStopResponse> stops
    ) {
    }

    public enum AllowedStatusTarget {
        IN_DELIVERY,
        DELIVERED
    }

    public record DeliveryStatusUpdate(@NotNull AllowedStatusTarget status) {
    }

    public record SlotAvailabilityRequest(@NotBlank String postalCode) {
    }

    public record SlotAvailabilityResponse(boolean available) {
    }
}
