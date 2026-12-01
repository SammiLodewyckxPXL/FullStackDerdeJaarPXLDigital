package be.maaltijdboxen.recipeservice.repo;

import be.maaltijdboxen.recipeservice.domain.Recipe;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RecipeRepository extends JpaRepository<Recipe, UUID> {

    @Query("""
            select distinct r from Recipe r
            left join fetch r.ingredients ri
            left join fetch ri.ingredient
            where r.id = :id
            """)
    Optional<Recipe> findDetailedById(UUID id);

    @Query("""
            select distinct r from Recipe r
            left join fetch r.ingredients ri
            left join fetch ri.ingredient
            where r.id in :ids
            """)
    List<Recipe> findDetailedByIdIn(Collection<UUID> ids);
}
