package be.maaltijdboxen.recipeservice.service;

import be.maaltijdboxen.recipeservice.api.ApiException;
import be.maaltijdboxen.recipeservice.api.RecipeDtos.IngredientResponse;
import be.maaltijdboxen.recipeservice.api.RecipeDtos.IngredientWrite;
import be.maaltijdboxen.recipeservice.api.RecipeDtos.RecipeResponse;
import be.maaltijdboxen.recipeservice.api.RecipeDtos.RecipeWrite;
import be.maaltijdboxen.recipeservice.domain.Ingredient;
import be.maaltijdboxen.recipeservice.domain.IngredientNames;
import be.maaltijdboxen.recipeservice.domain.MenuItem;
import be.maaltijdboxen.recipeservice.domain.MenuWeek;
import be.maaltijdboxen.recipeservice.domain.Recipe;
import be.maaltijdboxen.recipeservice.domain.RecipeIngredient;
import be.maaltijdboxen.recipeservice.domain.WeekDates;
import be.maaltijdboxen.recipeservice.repo.IngredientRepository;
import be.maaltijdboxen.recipeservice.repo.MenuItemRepository;
import be.maaltijdboxen.recipeservice.repo.MenuWeekRepository;
import be.maaltijdboxen.recipeservice.repo.RecipeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class RecipeApplicationService {

    private final RecipeRepository recipes;
    private final IngredientRepository ingredients;
    private final MenuWeekRepository weeks;
    private final MenuItemRepository menuItems;

    public RecipeApplicationService(RecipeRepository recipes, IngredientRepository ingredients,
                                    MenuWeekRepository weeks, MenuItemRepository menuItems) {
        this.recipes = recipes;
        this.ingredients = ingredients;
        this.weeks = weeks;
        this.menuItems = menuItems;
    }

    @Transactional(readOnly = true)
    public List<RecipeResponse> weekMenu(LocalDate weekStartDate) {
        LocalDate week = weekStartDate == null ? WeekDates.currentWeekStart() : requireMonday(weekStartDate);
        List<MenuItem> items = menuItems.findByMenuWeek_WeekStartDateOrderByPositionAsc(week);
        if (items.isEmpty()) {
            return List.of();
        }
        Map<UUID, Recipe> byId = recipes.findDetailedByIdIn(items.stream().map(item -> item.getRecipe().getId()).toList())
                .stream()
                .collect(Collectors.toMap(Recipe::getId, Function.identity()));
        List<RecipeResponse> responses = new ArrayList<>();
        for (MenuItem item : items) {
            Recipe recipe = byId.get(item.getRecipe().getId());
            if (recipe != null) {
                responses.add(toResponse(recipe, week));
            }
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public RecipeResponse get(UUID id) {
        Recipe recipe = recipes.findDetailedById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Recept niet gevonden."));
        LocalDate current = WeekDates.currentWeekStart();
        LocalDate week = menuItems.findByRecipe_IdOrderByMenuWeek_WeekStartDateDesc(id).stream()
                .map(item -> item.getMenuWeek().getWeekStartDate())
                .filter(current::equals)
                .findFirst()
                .orElseGet(() -> menuItems.findByRecipe_IdOrderByMenuWeek_WeekStartDateDesc(id).stream()
                        .map(item -> item.getMenuWeek().getWeekStartDate())
                        .findFirst()
                        .orElse(current));
        return toResponse(recipe, week);
    }

    public RecipeResponse create(RecipeWrite request) {
        LocalDate week = requireMonday(request.weekStartDate());
        Recipe recipe = new Recipe(UUID.randomUUID());
        apply(recipe, request);
        recipes.save(recipe);
        attach(recipe, week);
        return toResponse(recipes.findDetailedById(recipe.getId()).orElseThrow(), week);
    }

    public RecipeResponse replace(UUID id, RecipeWrite request) {
        LocalDate week = requireMonday(request.weekStartDate());
        Recipe recipe = recipes.findDetailedById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Recept niet gevonden."));
        recipe.getIngredients().clear();
        recipes.flush();
        apply(recipe, request);
        menuItems.deleteByRecipe_Id(id);
        menuItems.flush();
        attach(recipe, week);
        return toResponse(recipes.findDetailedById(id).orElseThrow(), week);
    }

    private void apply(Recipe recipe, RecipeWrite request) {
        recipe.setName(request.name().trim());
        recipe.setDescription(request.description());
        recipe.setImage(request.image());
        recipe.setCategory(request.category().trim());
        recipe.setPrepTimeMinutes(request.prepTimeMinutes());
        recipe.setServings(request.servings());
        recipe.replaceAllergens(request.allergens() == null ? List.of() : request.allergens());
        recipe.replaceTags(request.tags() == null ? List.of() : request.tags());
        Set<String> seen = new HashSet<>();
        for (IngredientWrite line : request.ingredients()) {
            String normalized = IngredientNames.normalize(line.name());
            if (!seen.add(normalized + "|" + line.unit())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                        "Een recept mag een ingrediënt met dezelfde eenheid maar één keer bevatten.");
            }
            Ingredient ingredient = ingredients.findByNormalizedNameAndUnit(normalized, line.unit())
                    .orElseGet(() -> ingredients.save(new Ingredient(UUID.randomUUID(), line.name().trim(), normalized, line.unit())));
            if (!ingredient.getName().equals(line.name().trim())) {
                ingredient.setName(line.name().trim());
            }
            recipe.getIngredients().add(new RecipeIngredient(UUID.randomUUID(), recipe, ingredient, line.quantity(), line.unit()));
        }
    }

    private void attach(Recipe recipe, LocalDate weekStart) {
        MenuWeek week = weeks.findById(weekStart).orElseGet(() -> weeks.save(new MenuWeek(weekStart)));
        int position = menuItems.countByMenuWeek_WeekStartDate(weekStart) + 1;
        menuItems.save(new MenuItem(UUID.randomUUID(), week, recipe, position));
    }

    private LocalDate requireMonday(LocalDate date) {
        if (!WeekDates.isMonday(date)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "weekStartDate moet een maandag zijn.");
        }
        return date;
    }

    private RecipeResponse toResponse(Recipe recipe, LocalDate weekStartDate) {
        List<IngredientResponse> lines = recipe.getIngredients().stream()
                .map(line -> new IngredientResponse(
                        line.getIngredient().getId(),
                        line.getIngredient().getName(),
                        line.getQuantity(),
                        line.getUnit()))
                .toList();
        return new RecipeResponse(
                recipe.getId(),
                recipe.getName(),
                recipe.getDescription(),
                recipe.getImage(),
                recipe.getCategory(),
                recipe.getPrepTimeMinutes(),
                recipe.getServings(),
                List.copyOf(recipe.getAllergens()),
                List.copyOf(recipe.getTags()),
                weekStartDate,
                lines);
    }
}
