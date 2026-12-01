package be.maaltijdboxen.recipeservice.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.UUID;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"menu_week_start_date", "recipe_id"}))
public class MenuItem {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "menu_week_start_date", nullable = false)
    private MenuWeek menuWeek;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipe_id", nullable = false)
    private Recipe recipe;

    @Column(nullable = false)
    private int position;

    protected MenuItem() {
    }

    public MenuItem(UUID id, MenuWeek menuWeek, Recipe recipe, int position) {
        this.id = id;
        this.menuWeek = menuWeek;
        this.recipe = recipe;
        this.position = position;
    }

    public MenuWeek getMenuWeek() {
        return menuWeek;
    }

    public Recipe getRecipe() {
        return recipe;
    }

    public int getPosition() {
        return position;
    }
}
