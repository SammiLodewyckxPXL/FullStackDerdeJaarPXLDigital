package be.maaltijdboxen.recipeservice.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import java.time.LocalDate;

@Entity
public class MenuWeek {

    @Id
    private LocalDate weekStartDate;

    protected MenuWeek() {
    }

    public MenuWeek(LocalDate weekStartDate) {
        this.weekStartDate = weekStartDate;
    }

    public LocalDate getWeekStartDate() {
        return weekStartDate;
    }
}
