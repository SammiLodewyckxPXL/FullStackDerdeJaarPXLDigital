package be.maaltijdboxen.deliveryservice.service;

import be.maaltijdboxen.deliveryservice.domain.DeliveryAddress;
import be.maaltijdboxen.deliveryservice.domain.DeliveryRun;
import be.maaltijdboxen.deliveryservice.domain.DeliverySlot;
import be.maaltijdboxen.deliveryservice.domain.DeliveryStop;
import be.maaltijdboxen.deliveryservice.repo.DeliveryRunRepository;
import be.maaltijdboxen.deliveryservice.repo.DeliverySlotRepository;
import be.maaltijdboxen.deliveryservice.repo.DeliveryStopRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Set;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "delivery.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DeliverySeeder implements ApplicationRunner {

    private static final ZoneId BRUSSELS = ZoneId.of("Europe/Brussels");
    private static final Set<String> POSTAL_CODES = Set.of("3500", "3501", "3600", "3000", "2000", "1000", "9000");

    private static final LocalTime EARLY_START = LocalTime.of(17, 0);
    private static final LocalTime EARLY_END = LocalTime.of(19, 0);
    private static final LocalTime LATE_START = LocalTime.of(19, 0);
    private static final LocalTime LATE_END = LocalTime.of(21, 0);

    private static final UUID DEMO_ORDER_ID = UUID.fromString("ef670c22-78c7-49c5-bce7-2efc4a31a36c");
    private static final UUID DEMO_CUSTOMER_ID = UUID.fromString("dd5729ad-46c1-4bf8-a7bd-85d3892e1b54");
    private static final UUID DEMO_STOP_ID = UUID.fromString("bc9c60fc-8393-44c9-85bd-b706a9e3be85");

    private final DeliverySlotRepository slots;
    private final DeliveryRunRepository runs;
    private final DeliveryStopRepository stops;
    private final UUID defaultDriverId;
    private final int horizonMonths;

    public DeliverySeeder(DeliverySlotRepository slots,
                          DeliveryRunRepository runs,
                          DeliveryStopRepository stops,
                          @Value("${delivery.default-driver-id}") UUID defaultDriverId,
                          @Value("${demo.seed.horizon-months:3}") int horizonMonths) {
        this.slots = slots;
        this.runs = runs;
        this.stops = stops;
        this.defaultDriverId = defaultDriverId;
        this.horizonMonths = Math.max(1, horizonMonths);
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        LocalDate today = LocalDate.now(BRUSSELS);
        LocalDate horizonEnd = today.plusMonths(horizonMonths);
        for (LocalDate date = today; !date.isAfter(horizonEnd); date = date.plusDays(1)) {
            ensureSlot(date, EARLY_START, EARLY_END, 8);
            ensureSlot(date, LATE_START, LATE_END, 6);
        }
        seedDemoStop(today);
    }

    private void ensureSlot(LocalDate date, LocalTime startsAt, LocalTime endsAt, int capacity) {
        if (slots.existsByDeliveryDateAndStartsAt(date, startsAt)) {
            return;
        }
        slots.save(new DeliverySlot(slotId(date, startsAt), date, startsAt, endsAt, POSTAL_CODES, capacity));
    }

    private UUID slotId(LocalDate date, LocalTime startsAt) {
        return UUID.nameUUIDFromBytes(
                ("delivery-slot|" + date + "|" + startsAt).getBytes(StandardCharsets.UTF_8));
    }

    private void seedDemoStop(LocalDate today) {
        DeliverySlot target = slots.findByDeliveryDateOrderByStartsAtAsc(today.plusDays(1)).stream()
                .findFirst()
                .or(() -> slots.findByDeliveryDateOrderByStartsAtAsc(today).stream().findFirst())
                .orElse(null);
        if (target == null) {
            return;
        }

        DeliveryStop existing = stops.findByOrderId(DEMO_ORDER_ID).orElse(null);
        if (existing != null) {
            DeliverySlot current = slots.findById(existing.getDeliveryRun().getDeliverySlotId()).orElse(null);
            if (current != null && !current.getDeliveryDate().isBefore(today)) {
                return;
            }
            stops.delete(existing);
            stops.flush();
        }

        DeliveryRun run = runs.findFirstByDeliverySlotId(target.getId())
                .orElseGet(() -> runs.save(new DeliveryRun(UUID.randomUUID(), target.getId(), defaultDriverId)));
        DeliveryAddress address = new DeliveryAddress(
                "Jamie Vermeulen", "Stationsstraat", "10", "3500", "Hasselt");
        DeliveryStop stop = new DeliveryStop(
                DEMO_STOP_ID, DEMO_ORDER_ID, DEMO_CUSTOMER_ID, address, run.getStops().size() + 1);
        run.addStop(stop);
        runs.save(run);
    }
}
