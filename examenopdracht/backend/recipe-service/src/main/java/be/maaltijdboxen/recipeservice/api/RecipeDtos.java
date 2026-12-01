package be.maaltijdboxen.recipeservice.api;

import be.maaltijdboxen.recipeservice.domain.Unit;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class RecipeDtos {

    private RecipeDtos() {
    }

    public record IngredientWrite(
            @NotBlank String name,
            @NotNull @Positive BigDecimal quantity,
            @NotNull Unit unit
    ) {
    }

    public record IngredientResponse(UUID ingredientId, String name, BigDecimal quantity, Unit unit) {
    }

    public record RecipeWrite(
            @NotBlank String name,
            @NotNull String description,
            @NotNull String image,
            @NotBlank String category,
            @NotNull @Positive Integer prepTimeMinutes,
            @NotNull @Positive Integer servings,
            @NotNull List<String> allergens,
            @NotNull List<String> tags,
            @NotNull LocalDate weekStartDate,
            @NotEmpty List<@Valid IngredientWrite> ingredients
    ) {
    }

    public record RecipeResponse(
            UUID id,
            String name,
            String description,
            String image,
            String category,
            int prepTimeMinutes,
            int servings,
            List<String> allergens,
            List<String> tags,
            LocalDate weekStartDate,
            List<IngredientResponse> ingredients
    ) {
    }
}
