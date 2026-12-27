package be.maaltijdboxen.deliveryservice.repo;

import be.maaltijdboxen.deliveryservice.domain.DeliveryOutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DeliveryOutboxEventRepository extends JpaRepository<DeliveryOutboxEvent, UUID> {

    List<DeliveryOutboxEvent> findTop50ByPublishedAtIsNullOrderByOccurredAtAsc();
}
