package be.maaltijdboxen.orderservice.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "order_lines")
public class OrderLine {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(name = "recipe_id", nullable = false)
    private UUID recipeId;

    @Column(name = "recipe_name", nullable = false)
    private String recipeName;

    @Column(name = "recipe_servings", nullable = false)
    private int recipeServings;

    protected OrderLine() {
    }

    public OrderLine(UUID id, UUID recipeId, String recipeName, int recipeServings) {
        this.id = id;
        this.recipeId = recipeId;
        this.recipeName = recipeName;
        this.recipeServings = recipeServings;
    }

    void assignTo(Order order) {
        this.order = order;
    }

    public UUID getId() {
        return id;
    }

    public Order getOrder() {
        return order;
    }

    public UUID getRecipeId() {
        return recipeId;
    }

    public String getRecipeName() {
        return recipeName;
    }

    public int getRecipeServings() {
        return recipeServings;
    }
}
