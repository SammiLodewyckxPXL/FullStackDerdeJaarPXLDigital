package be.maaltijdboxen.recipeservice.api;

import be.maaltijdboxen.recipeservice.api.RecipeDtos.RecipeResponse;
import be.maaltijdboxen.recipeservice.api.RecipeDtos.RecipeWrite;
import be.maaltijdboxen.recipeservice.security.RequireRole;
import be.maaltijdboxen.recipeservice.security.Role;
import be.maaltijdboxen.recipeservice.security.UserContextHolder;
import be.maaltijdboxen.recipeservice.service.RecipeApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/recipes")
public class RecipeController {

    private final RecipeApplicationService recipes;

    public RecipeController(RecipeApplicationService recipes) {
        this.recipes = recipes;
    }

    @GetMapping
    @RequireRole({Role.KLANT, Role.MEDEWERKER})
    public List<RecipeResponse> week(@RequestParam(required = false) LocalDate weekStartDate) {
        UserContextHolder.require(Role.KLANT, Role.MEDEWERKER);
        return recipes.weekMenu(weekStartDate);
    }

    @GetMapping("/{id}")
    @RequireRole({Role.KLANT, Role.MEDEWERKER})
    public RecipeResponse get(@PathVariable UUID id) {
        UserContextHolder.require(Role.KLANT, Role.MEDEWERKER);
        return recipes.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequireRole(Role.MEDEWERKER)
    public RecipeResponse create(@Valid @RequestBody RecipeWrite request) {
        UserContextHolder.require(Role.MEDEWERKER);
        return recipes.create(request);
    }

    @PutMapping("/{id}")
    @RequireRole(Role.MEDEWERKER)
    public RecipeResponse replace(@PathVariable UUID id, @Valid @RequestBody RecipeWrite request) {
        UserContextHolder.require(Role.MEDEWERKER);
        return recipes.replace(id, request);
    }
}
