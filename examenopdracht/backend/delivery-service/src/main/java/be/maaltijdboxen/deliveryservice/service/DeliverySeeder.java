package be.maaltijdboxen.deliveryservice.service;

import be.maaltijdboxen.deliveryservice.domain.DeliverySlot;
import be.maaltijdboxen.deliveryservice.repo.DeliverySlotRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.Set;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "delivery.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DeliverySeeder implements ApplicationRunner {

    private static final ZoneId BRUSSELS = ZoneId.of("Europe/Brussels");
    private static final Set<String> POSTAL_CODES = Set.of("3500", "3501", "3600", "3000", "2000", "1000", "9000");

    private final DeliverySlotRepository slots;

    public DeliverySeeder(DeliverySlotRepository slots) {
        this.slots = slots;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (slots.count() > 0) {
            return;
        }
        LocalDate weekStart = LocalDate.now(BRUSSELS).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate today = LocalDate.now(BRUSSELS);

        slots.save(new DeliverySlot(
                UUID.fromString("3a94aadc-e10a-4f8e-b5d1-3836960e0279"),
                weekStart.plusDays(2), LocalTime.of(17, 0), LocalTime.of(19, 0), POSTAL_CODES, 8));
        slots.save(new DeliverySlot(
                UUID.fromString("a1b2c3d4-e5f6-4a7b-8c9d-0e1f2a3b4c5d"),
                weekStart.plusDays(2), LocalTime.of(19, 0), LocalTime.of(21, 0), POSTAL_CODES, 5));
        slots.save(new DeliverySlot(
                UUID.fromString("f1e2d3c4-b5a6-4978-8695-a4b3c2d1e0f9"),
                weekStart.plusDays(4), LocalTime.of(17, 0), LocalTime.of(19, 0), POSTAL_CODES, 12));

        // Ensure slots exist for tomorrow and the following days regardless of weekday
        for (int offset = 0; offset <= 3; offset++) {
            LocalDate date = today.plusDays(offset);
            if (!date.equals(weekStart.plusDays(2)) && !date.equals(weekStart.plusDays(4))) {
                slots.save(new DeliverySlot(
                        UUID.randomUUID(), date, LocalTime.of(17, 0), LocalTime.of(19, 0), POSTAL_CODES, 8));
                slots.save(new DeliverySlot(
                        UUID.randomUUID(), date, LocalTime.of(19, 0), LocalTime.of(21, 0), POSTAL_CODES, 6));
            }
        }
    }
}
