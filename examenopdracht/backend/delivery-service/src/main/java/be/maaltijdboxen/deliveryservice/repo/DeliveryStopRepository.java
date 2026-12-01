package be.maaltijdboxen.deliveryservice.repo;

import be.maaltijdboxen.deliveryservice.domain.DeliveryStop;
import be.maaltijdboxen.deliveryservice.domain.DeliveryStopStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface DeliveryStopRepository extends JpaRepository<DeliveryStop, UUID> {

    long countByDeliveryRun_DeliverySlotIdAndStatusNot(UUID deliverySlotId, DeliveryStopStatus status);

    Optional<DeliveryStop> findByOrderId(UUID orderId);

    @Query("select s from DeliveryStop s join fetch s.deliveryRun where s.id = :id")
    Optional<DeliveryStop> findDetailedById(UUID id);
}
