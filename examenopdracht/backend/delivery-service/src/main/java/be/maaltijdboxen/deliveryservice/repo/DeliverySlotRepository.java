package be.maaltijdboxen.deliveryservice.repo;

import be.maaltijdboxen.deliveryservice.domain.DeliverySlot;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeliverySlotRepository extends JpaRepository<DeliverySlot, UUID> {

    List<DeliverySlot> findByDeliveryDateOrderByStartsAtAsc(LocalDate deliveryDate);

    boolean existsByDeliveryDateAndStartsAt(LocalDate deliveryDate, LocalTime startsAt);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from DeliverySlot s where s.id = :id")
    Optional<DeliverySlot> lockById(UUID id);
}
