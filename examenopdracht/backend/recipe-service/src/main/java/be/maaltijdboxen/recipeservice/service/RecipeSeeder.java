package be.maaltijdboxen.recipeservice.service;

import be.maaltijdboxen.recipeservice.domain.Ingredient;
import be.maaltijdboxen.recipeservice.domain.IngredientNames;
import be.maaltijdboxen.recipeservice.domain.MenuItem;
import be.maaltijdboxen.recipeservice.domain.MenuWeek;
import be.maaltijdboxen.recipeservice.domain.Recipe;
import be.maaltijdboxen.recipeservice.domain.RecipeIngredient;
import be.maaltijdboxen.recipeservice.domain.Unit;
import be.maaltijdboxen.recipeservice.domain.WeekDates;
import be.maaltijdboxen.recipeservice.repo.IngredientRepository;
import be.maaltijdboxen.recipeservice.repo.MenuItemRepository;
import be.maaltijdboxen.recipeservice.repo.MenuWeekRepository;
import be.maaltijdboxen.recipeservice.repo.RecipeRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "recipe.seed.enabled", havingValue = "true", matchIfMissing = true)
public class RecipeSeeder implements ApplicationRunner {

    private final RecipeRepository recipes;
    private final IngredientRepository ingredients;
    private final MenuWeekRepository weeks;
    private final MenuItemRepository menuItems;

    public RecipeSeeder(RecipeRepository recipes, IngredientRepository ingredients,
                        MenuWeekRepository weeks, MenuItemRepository menuItems) {
        this.recipes = recipes;
        this.ingredients = ingredients;
        this.weeks = weeks;
        this.menuItems = menuItems;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (recipes.count() > 0) {
            return;
        }
        LocalDate weekStart = WeekDates.currentWeekStart();
        MenuWeek week = weeks.findById(weekStart).orElseGet(() -> weeks.save(new MenuWeek(weekStart)));

        List<SeedRecipe> seed = List.of(
                new SeedRecipe(
                        "31b7b14a-39bd-4b37-8aa4-5946c5a74b90",
                        "Pasta pesto",
                        "Frisse basilicumpesto met geroosterde pijnboompitten en Parmezaan.",
                        "herb", "Vegetarisch", 25, 2,
                        List.of("Noten", "Melk"), List.of("Favoriet", "Snel"),
                        List.of(
                                new SeedIngredient("ab41d04d-18dd-4b7f-bfee-bf37b5f0619f", "Pasta", "200", Unit.g),
                                new SeedIngredient("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb", "Basilicum", "25", Unit.g),
                                new SeedIngredient("cccccccc-cccc-4ccc-8ccc-cccccccccccc", "Pijnboompitten", "30", Unit.g)
                        )),
                new SeedRecipe(
                        "37a14a27-9dd7-4a2d-b20d-2b4d55da9130",
                        "Risotto met champignons",
                        "Romige risotto met gele ui, witte wijn en verse peterselie.",
                        "citrus", "Vegetarisch", 35, 2,
                        List.of("Melk", "Sulfiet"), List.of("Comfort"),
                        List.of(
                                new SeedIngredient("dddddddd-dddd-4ddd-8ddd-dddddddddddd", "Arborio rijst", "180", Unit.g),
                                new SeedIngredient("eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee", "Champignons", "250", Unit.g),
                                new SeedIngredient("ffffffff-ffff-4fff-8fff-ffffffffffff", "Parmesan", "50", Unit.g)
                        )),
                new SeedRecipe(
                        "5c2f1e37-8f0a-4d1f-9f0a-4a7c2d9b3e11",
                        "Gebakken zalm",
                        "Zalm uit de oven met citroen, dille en een frisse komkommersalade.",
                        "blue", "Vis", 30, 2,
                        List.of("Vis"), List.of("Favoriet", "Eiwitrijk"),
                        List.of(
                                new SeedIngredient("11111111-2222-4333-8444-555555555555", "Zalmfilet", "300", Unit.g),
                                new SeedIngredient("22222222-3333-4444-8555-666666666666", "Komkommer", "1", Unit.stuk),
                                new SeedIngredient("33333333-4444-4555-8666-777777777777", "Citroen", "1", Unit.stuk)
                        )),
                new SeedRecipe(
                        "8b8f3d5a-0c1e-4a8e-a43b-7f7e2a9d1c22",
                        "Groene curry",
                        "Een milde curry met broccoli, courgette en kokosmelk.",
                        "green", "Vegetarisch", 30, 2,
                        List.of("Soja"), List.of("Vegan", "Snel"),
                        List.of(
                                new SeedIngredient("44444444-5555-4666-8777-888888888888", "Broccoli", "300", Unit.g),
                                new SeedIngredient("55555555-6666-4777-8888-999999999999", "Kokosmelk", "400", Unit.ml),
                                new SeedIngredient("66666666-7777-4888-8999-aaaaaaaaaaaa", "Courgette", "1", Unit.stuk)
                        )),
                new SeedRecipe(
                        "a3d7c2b1-6e4f-4a2e-8f3a-1b2c3d4e5f60",
                        "Kip met rozemarijn",
                        "Malse kipfilet met krieltjes en een frisse salade.",
                        "rose", "Vlees", 40, 2,
                        List.of(), List.of("Klassiek"),
                        List.of(
                                new SeedIngredient("77777777-8888-4999-8aaa-bbbbbbbbbbbb", "Kipfilet", "350", Unit.g),
                                new SeedIngredient("88888888-9999-4aaa-8bbb-cccccccccccc", "Krieltjes", "400", Unit.g),
                                new SeedIngredient("99999999-aaaa-4bbb-8ccc-dddddddddddd", "Rozemarijn", "5", Unit.g)
                        )),
                new SeedRecipe(
                        "c4e5f6a7-8b9c-4d0e-9f1a-2b3c4d5e6f70",
                        "Herfstsalade",
                        "Een kleurrijke salade met pompoen, appel en geroosterde zaden.",
                        "berry", "Vegetarisch", 20, 2,
                        List.of("Noten"), List.of("Vegan", "Favoriet"),
                        List.of(
                                new SeedIngredient("aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee", "Pompoen", "300", Unit.g),
                                new SeedIngredient("bbbbbbbb-cccc-4ddd-8eee-ffffffffffff", "Appel", "1", Unit.stuk),
                                new SeedIngredient("cccccccc-dddd-4eee-8fff-000000000000", "Pompoenzaden", "30", Unit.g)
                        ))
        );

        int position = 1;
        for (SeedRecipe entry : seed) {
            Recipe recipe = new Recipe(UUID.fromString(entry.id()));
            recipe.setName(entry.name());
            recipe.setDescription(entry.description());
            recipe.setImage(entry.image());
            recipe.setCategory(entry.category());
            recipe.setPrepTimeMinutes(entry.prepTimeMinutes());
            recipe.setServings(entry.servings());
            recipe.replaceAllergens(entry.allergens());
            recipe.replaceTags(entry.tags());
            for (SeedIngredient ing : entry.ingredients()) {
                String normalized = IngredientNames.normalize(ing.name());
                Ingredient ingredient = ingredients.findByNormalizedNameAndUnit(normalized, ing.unit())
                        .orElseGet(() -> ingredients.save(new Ingredient(
                                UUID.fromString(ing.id()), ing.name(), normalized, ing.unit())));
                recipe.getIngredients().add(new RecipeIngredient(
                        UUID.randomUUID(), recipe, ingredient, new BigDecimal(ing.quantity()), ing.unit()));
            }
            recipes.save(recipe);
            menuItems.save(new MenuItem(UUID.randomUUID(), week, recipe, position++));
        }
    }

    private record SeedIngredient(String id, String name, String quantity, Unit unit) {
    }

    private record SeedRecipe(
            String id, String name, String description, String image, String category,
            int prepTimeMinutes, int servings, List<String> allergens, List<String> tags,
            List<SeedIngredient> ingredients
    ) {
    }
}
