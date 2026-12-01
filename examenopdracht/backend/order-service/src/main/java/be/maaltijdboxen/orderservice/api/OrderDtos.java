package be.maaltijdboxen.orderservice.api;

import be.maaltijdboxen.orderservice.domain.OrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class OrderDtos {

    private OrderDtos() {
    }

    public record DeliveryAddress(
            @NotBlank String recipientName,
            @NotBlank String street,
            @NotBlank String houseNumber,
            @NotBlank String postalCode,
            @NotBlank String city
    ) {
    }

    public record OrderCreate(
            @NotEmpty List<@NotNull UUID> recipeIds,
            @NotNull @Positive Integer personCount,
            @NotNull UUID deliverySlotId,
            @Valid @NotNull DeliveryAddress deliveryAddress
    ) {
    }

    public record OrderLine(UUID recipeId, String recipeName, int recipeServings) {
    }

    public record OrderResponse(
            UUID id,
            UUID customerId,
            OrderStatus status,
            List<OrderLine> orderLines,
            int personCount,
            UUID deliverySlotId,
            DeliveryAddress deliveryAddress,
            Instant createdAt,
            Instant updatedAt
    ) {
    }
}
