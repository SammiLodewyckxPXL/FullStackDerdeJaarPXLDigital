package be.maaltijdboxen.deliveryservice;

import be.maaltijdboxen.deliveryservice.repo.DeliverySlotRepository;
import be.maaltijdboxen.deliveryservice.repo.DeliveryStopRepository;
import be.maaltijdboxen.deliveryservice.service.DeliverySeeder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "delivery.seed.enabled=true")
class DeliverySeederTests {

    private static final ZoneId BRUSSELS = ZoneId.of("Europe/Brussels");
    private static final UUID DEMO_ORDER_ID = UUID.fromString("ef670c22-78c7-49c5-bce7-2efc4a31a36c");

    @Autowired
    private DeliverySeeder seeder;

    @Autowired
    private DeliverySlotRepository slots;

    @Autowired
    private DeliveryStopRepository stops;

    @Test
    void seedVultDrieMaandenSlotsEnEenDemoLeveringEnBlijftIdempotent() {
        LocalDate today = LocalDate.now(BRUSSELS);
        LocalDate horizon = today.plusMonths(3);

        assertThat(slots.existsByDeliveryDateAndStartsAt(today, LocalTime.of(17, 0))).isTrue();
        assertThat(slots.existsByDeliveryDateAndStartsAt(today, LocalTime.of(19, 0))).isTrue();
        assertThat(slots.existsByDeliveryDateAndStartsAt(horizon, LocalTime.of(17, 0))).isTrue();
        assertThat(stops.findByOrderId(DEMO_ORDER_ID)).isPresent();

        long slotCount = slots.count();
        long stopCount = stops.count();
        seeder.run(null);

        assertThat(slots.count()).isEqualTo(slotCount);
        assertThat(stops.count()).isEqualTo(stopCount);
    }
}
