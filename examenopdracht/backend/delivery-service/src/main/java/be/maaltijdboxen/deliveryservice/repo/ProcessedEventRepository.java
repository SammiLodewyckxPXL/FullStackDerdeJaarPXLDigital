package be.maaltijdboxen.deliveryservice.repo;

import be.maaltijdboxen.deliveryservice.domain.ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, UUID> {
}
