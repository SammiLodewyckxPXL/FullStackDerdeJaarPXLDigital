package be.maaltijdboxen.recipeservice.repo;

import be.maaltijdboxen.recipeservice.domain.Ingredient;
import be.maaltijdboxen.recipeservice.domain.Unit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface IngredientRepository extends JpaRepository<Ingredient, UUID> {
    Optional<Ingredient> findByNormalizedNameAndUnit(String normalizedName, Unit unit);
}
