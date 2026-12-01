package be.maaltijdboxen.orderservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@FeignClient(name = "recipe-service", fallbackFactory = ClientFallbacks.RecipeFallbackFactory.class)
public interface RecipeClient {

    @GetMapping("/api/recipes/{id}")
    RecipeDetails getRecipe(@PathVariable("id") UUID id);

    record RecipeIngredientDetails(UUID ingredientId, String name, BigDecimal quantity, String unit) {
    }

    record RecipeDetails(UUID id, String name, int servings, List<RecipeIngredientDetails> ingredients) {
    }
}
