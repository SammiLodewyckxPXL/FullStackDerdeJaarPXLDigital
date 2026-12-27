package be.maaltijdboxen.deliveryservice;

import be.maaltijdboxen.deliveryservice.domain.DeliveryAddress;
import be.maaltijdboxen.deliveryservice.domain.DeliveryRun;
import be.maaltijdboxen.deliveryservice.domain.DeliverySlot;
import be.maaltijdboxen.deliveryservice.domain.DeliveryStop;
import be.maaltijdboxen.deliveryservice.repo.DeliveryRunRepository;
import be.maaltijdboxen.deliveryservice.repo.DeliverySlotRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class DeliveryPostgresIntegrationTests {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private DeliverySlotRepository slotRepository;

    @Autowired
    private DeliveryRunRepository runRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void slaatLeverslotLeverritEnStopOpInEchtePostgres() {
        String databaseProduct = jdbcTemplate.queryForObject("select version()", String.class);
        assertThat(databaseProduct).contains("PostgreSQL");

        UUID slotId = UUID.randomUUID();
        UUID driverId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        DeliverySlot slot = new DeliverySlot(slotId, LocalDate.of(2026, 12, 20),
                LocalTime.of(17, 0), LocalTime.of(19, 0), Set.of("3500", "3501"), 3);
        slotRepository.saveAndFlush(slot);

        DeliveryRun run = new DeliveryRun(UUID.randomUUID(), slotId, driverId);
        run.addStop(new DeliveryStop(UUID.randomUUID(), orderId, UUID.randomUUID(),
                new DeliveryAddress("An Voorbeeld", "Stationsstraat", "10", "3500", "Hasselt"), 1));
        runRepository.saveAndFlush(run);
        entityManager.clear();

        DeliverySlot storedSlot = slotRepository.findById(slotId).orElseThrow();
        DeliveryRun storedRun = runRepository.findDistinctByDriverIdWithStops(driverId).getFirst();

        assertThat(storedSlot.getPostalCodes()).containsExactlyInAnyOrder("3500", "3501");
        assertThat(storedRun.getDeliverySlotId()).isEqualTo(slotId);
        assertThat(storedRun.getStops()).hasSize(1);
        assertThat(storedRun.getStops().getFirst().getOrderId()).isEqualTo(orderId);
        assertThat(storedRun.getStops().getFirst().getDeliveryAddress().getCity()).isEqualTo("Hasselt");
    }
}
