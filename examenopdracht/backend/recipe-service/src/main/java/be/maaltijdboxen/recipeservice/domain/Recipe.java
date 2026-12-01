package be.maaltijdboxen.recipeservice.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
public class Recipe {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, length = 4000)
    private String description;

    @Column(nullable = false)
    private String image;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private int prepTimeMinutes;

    @Column(nullable = false)
    private int servings;

    @ElementCollection
    @CollectionTable(name = "recipe_allergen", joinColumns = @JoinColumn(name = "recipe_id"))
    @Column(name = "allergen", nullable = false)
    @OrderColumn(name = "position")
    private List<String> allergens = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "recipe_tag", joinColumns = @JoinColumn(name = "recipe_id"))
    @Column(name = "tag", nullable = false)
    @OrderColumn(name = "position")
    private List<String> tags = new ArrayList<>();

    @OneToMany(mappedBy = "recipe", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RecipeIngredient> ingredients = new ArrayList<>();

    protected Recipe() {
    }

    public Recipe(UUID id) {
        this.id = id;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public int getPrepTimeMinutes() {
        return prepTimeMinutes;
    }

    public void setPrepTimeMinutes(int prepTimeMinutes) {
        this.prepTimeMinutes = prepTimeMinutes;
    }

    public int getServings() {
        return servings;
    }

    public void setServings(int servings) {
        this.servings = servings;
    }

    public List<String> getAllergens() {
        return allergens;
    }

    public void replaceAllergens(List<String> allergens) {
        this.allergens.clear();
        this.allergens.addAll(allergens);
    }

    public List<String> getTags() {
        return tags;
    }

    public void replaceTags(List<String> tags) {
        this.tags.clear();
        this.tags.addAll(tags);
    }

    public List<RecipeIngredient> getIngredients() {
        return ingredients;
    }
}
