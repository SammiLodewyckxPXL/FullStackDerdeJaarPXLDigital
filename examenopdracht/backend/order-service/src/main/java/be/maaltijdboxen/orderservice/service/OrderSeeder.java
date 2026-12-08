package be.maaltijdboxen.orderservice.service;

import be.maaltijdboxen.orderservice.domain.DeliveryAddress;
import be.maaltijdboxen.orderservice.domain.Order;
import be.maaltijdboxen.orderservice.domain.OrderLine;
import be.maaltijdboxen.orderservice.domain.OrderStatus;
import be.maaltijdboxen.orderservice.repo.OrderRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "order.seed.enabled", havingValue = "true", matchIfMissing = true)
public class OrderSeeder implements ApplicationRunner {

    private static final ZoneId BRUSSELS = ZoneId.of("Europe/Brussels");
    private static final UUID DEMO_CUSTOMER = UUID.fromString("dd5729ad-46c1-4bf8-a7bd-85d3892e1b54");
    private static final UUID PASTA_PESTO = UUID.fromString("31b7b14a-39bd-4b37-8aa4-5946c5a74b90");
    private static final UUID GEBAKKEN_ZALM = UUID.fromString("5c2f1e37-8f0a-4d1f-9f0a-4a7c2d9b3e11");

    private static final UUID CONFIRMED_ORDER_ID = UUID.fromString("ef670c22-78c7-49c5-bce7-2efc4a31a36c");
    private static final UUID DELIVERED_ORDER_ID = UUID.fromString("c53f1a70-8c4e-4f0b-a70b-04f9e1cb6a92");

    private final OrderRepository orders;

    public OrderSeeder(OrderRepository orders) {
        this.orders = orders;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!orders.existsById(CONFIRMED_ORDER_ID)) {
            seedConfirmed();
        }
        if (!orders.existsById(DELIVERED_ORDER_ID)) {
            seedDelivered();
        }
    }

    private void seedConfirmed() {
        DeliveryAddress address = address();
        LocalDate deliveryDate = LocalDate.now(BRUSSELS)
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.WEDNESDAY));
        Instant createdAt = Instant.now().minus(1, ChronoUnit.DAYS);

        Order confirmed = new Order(
                CONFIRMED_ORDER_ID,
                DEMO_CUSTOMER,
                OrderStatus.CONFIRMED,
                2,
                deliverySlotId(deliveryDate),
                address,
                createdAt,
                createdAt);
        confirmed.addLine(new OrderLine(UUID.randomUUID(), PASTA_PESTO, "Pasta pesto", 2));
        orders.save(confirmed);
    }

    private void seedDelivered() {
        DeliveryAddress address = address();
        LocalDate deliveryDate = LocalDate.now(BRUSSELS)
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.WEDNESDAY))
                .minusWeeks(2);
        Instant deliveredAt = Instant.now().minus(9, ChronoUnit.DAYS);

        Order delivered = new Order(
                DELIVERED_ORDER_ID,
                DEMO_CUSTOMER,
                OrderStatus.DELIVERED,
                2,
                deliverySlotId(deliveryDate),
                address,
                deliveredAt.minus(3, ChronoUnit.DAYS),
                deliveredAt);
        delivered.addLine(new OrderLine(UUID.randomUUID(), GEBAKKEN_ZALM, "Gebakken zalm", 2));
        orders.save(delivered);
    }

    private DeliveryAddress address() {
        return new DeliveryAddress("Jamie Vermeulen", "Stationsstraat", "10", "3500", "Hasselt");
    }

    private UUID deliverySlotId(LocalDate date) {
        return UUID.nameUUIDFromBytes(
                ("delivery-slot|" + date + "|17:00").getBytes(StandardCharsets.UTF_8));
    }
}
