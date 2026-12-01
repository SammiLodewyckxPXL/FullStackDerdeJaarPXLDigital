package be.maaltijdboxen.recipeservice.repo;

import be.maaltijdboxen.recipeservice.domain.MenuWeek;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;

public interface MenuWeekRepository extends JpaRepository<MenuWeek, LocalDate> {
}
