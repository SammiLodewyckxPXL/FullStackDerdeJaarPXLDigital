package be.maaltijdboxen.recipeservice;

import be.maaltijdboxen.recipeservice.domain.WeekDates;
import be.maaltijdboxen.recipeservice.repo.MenuItemRepository;
import be.maaltijdboxen.recipeservice.repo.RecipeRepository;
import be.maaltijdboxen.recipeservice.service.RecipeSeeder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "recipe.seed.enabled=true")
class RecipeSeederTests {

    @Autowired
    private RecipeSeeder seeder;

    @Autowired
    private RecipeRepository recipes;

    @Autowired
    private MenuItemRepository menuItems;

    @Test
    void seedVultHetMenuVoorDeKomendeDrieMaandenEnBlijftIdempotent() {
        LocalDate firstWeek = WeekDates.currentWeekStart();
        LocalDate horizon = LocalDate.now(WeekDates.BRUSSELS).plusMonths(3);

        assertThat(recipes.count()).isEqualTo(6);
        for (LocalDate week = firstWeek; !week.isAfter(horizon); week = week.plusWeeks(1)) {
            assertThat(menuItems.countByMenuWeek_WeekStartDate(week))
                    .as("menu voor week %s", week)
                    .isEqualTo(6);
        }

        long recipeCount = recipes.count();
        long menuItemCount = menuItems.count();
        seeder.run(null);

        assertThat(recipes.count()).isEqualTo(recipeCount);
        assertThat(menuItems.count()).isEqualTo(menuItemCount);
    }
}
