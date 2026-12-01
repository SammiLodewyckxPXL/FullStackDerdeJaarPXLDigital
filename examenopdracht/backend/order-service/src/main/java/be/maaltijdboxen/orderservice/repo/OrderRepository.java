package be.maaltijdboxen.orderservice.repo;

import be.maaltijdboxen.orderservice.domain.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    List<Order> findAllByCustomerIdOrderByCreatedAtDesc(UUID customerId);

    Optional<Order> findByIdAndCustomerId(UUID id, UUID customerId);
}
