package be.maaltijdboxen.deliveryservice.repo;

import be.maaltijdboxen.deliveryservice.domain.DeliveryRun;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeliveryRunRepository extends JpaRepository<DeliveryRun, UUID> {

    @Query("select distinct r from DeliveryRun r left join fetch r.stops where r.driverId = :driverId")
    List<DeliveryRun> findDistinctByDriverIdWithStops(UUID driverId);

    Optional<DeliveryRun> findFirstByDeliverySlotId(UUID deliverySlotId);
}
