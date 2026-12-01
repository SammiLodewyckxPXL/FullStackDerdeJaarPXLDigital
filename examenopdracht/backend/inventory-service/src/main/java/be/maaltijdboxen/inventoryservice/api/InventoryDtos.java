package be.maaltijdboxen.inventoryservice.api;

import be.maaltijdboxen.inventoryservice.domain.Unit;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class InventoryDtos {

    private InventoryDtos() {
    }

    public record InventoryItem(
            UUID ingredientId,
            String ingredientName,
            Unit unit,
            BigDecimal quantityOnHand,
            BigDecimal quantityReserved,
            BigDecimal availableQuantity,
            BigDecimal reorderThreshold,
            boolean lowStock
    ) {
    }

    public record RestockRequest(@NotNull @Positive BigDecimal quantityToAdd) {
    }

    public record Requirement(
            @NotNull UUID ingredientId,
            @NotNull @Positive BigDecimal quantity,
            @NotNull Unit unit,
            String name
    ) {
    }

    public record StockCheckRequest(@NotEmpty List<@Valid Requirement> requirements) {
    }

    public record Shortage(UUID ingredientId, BigDecimal requested, BigDecimal available, String unit) {
    }

    public record StockCheckResponse(boolean available, List<Shortage> shortages) {
    }
}
