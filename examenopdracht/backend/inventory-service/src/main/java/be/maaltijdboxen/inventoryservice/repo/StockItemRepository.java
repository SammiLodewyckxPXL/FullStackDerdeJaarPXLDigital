package be.maaltijdboxen.inventoryservice.repo;

import be.maaltijdboxen.inventoryservice.domain.StockItem;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StockItemRepository extends JpaRepository<StockItem, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from StockItem s where s.ingredientId = :id")
    Optional<StockItem> lockById(UUID id);

    List<StockItem> findAllByOrderByIngredientNameAsc();
}
