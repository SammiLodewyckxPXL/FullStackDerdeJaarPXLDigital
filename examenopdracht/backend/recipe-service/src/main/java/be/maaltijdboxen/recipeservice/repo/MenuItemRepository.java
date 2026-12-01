package be.maaltijdboxen.recipeservice.repo;

import be.maaltijdboxen.recipeservice.domain.MenuItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface MenuItemRepository extends JpaRepository<MenuItem, UUID> {
    List<MenuItem> findByMenuWeek_WeekStartDateOrderByPositionAsc(LocalDate weekStartDate);

    List<MenuItem> findByRecipe_IdOrderByMenuWeek_WeekStartDateDesc(UUID recipeId);

    void deleteByRecipe_Id(UUID recipeId);

    int countByMenuWeek_WeekStartDate(LocalDate weekStartDate);
}
