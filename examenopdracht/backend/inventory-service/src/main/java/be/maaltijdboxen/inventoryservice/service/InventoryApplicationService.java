package be.maaltijdboxen.inventoryservice.service;

import be.maaltijdboxen.inventoryservice.api.ApiException;
import be.maaltijdboxen.inventoryservice.api.InventoryDtos.InventoryItem;
import be.maaltijdboxen.inventoryservice.api.InventoryDtos.Requirement;
import be.maaltijdboxen.inventoryservice.api.InventoryDtos.Shortage;
import be.maaltijdboxen.inventoryservice.api.InventoryDtos.StockCheckResponse;
import be.maaltijdboxen.inventoryservice.domain.InventoryReservation;
import be.maaltijdboxen.inventoryservice.domain.InventoryReservationLine;
import be.maaltijdboxen.inventoryservice.domain.ProcessedEvent;
import be.maaltijdboxen.inventoryservice.domain.ReservationStatus;
import be.maaltijdboxen.inventoryservice.domain.StockItem;
import be.maaltijdboxen.inventoryservice.domain.Unit;
import be.maaltijdboxen.inventoryservice.repo.InventoryReservationRepository;
import be.maaltijdboxen.inventoryservice.repo.ProcessedEventRepository;
import be.maaltijdboxen.inventoryservice.repo.StockItemRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class InventoryApplicationService {

    private final StockItemRepository stock;
    private final InventoryReservationRepository reservations;
    private final ProcessedEventRepository processedEvents;

    public InventoryApplicationService(StockItemRepository stock, InventoryReservationRepository reservations,
                                       ProcessedEventRepository processedEvents) {
        this.stock = stock;
        this.reservations = reservations;
        this.processedEvents = processedEvents;
    }

    @Transactional(readOnly = true)
    public List<InventoryItem> list(boolean lowStockOnly) {
        return stock.findAllByOrderByIngredientNameAsc().stream()
                .map(this::toItem)
                .filter(item -> !lowStockOnly || item.lowStock())
                .toList();
    }

    public InventoryItem restock(UUID ingredientId, BigDecimal quantityToAdd) {
        StockItem item = stock.findById(ingredientId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Voorraaditem niet gevonden."));
        item.setQuantityOnHand(item.getQuantityOnHand().add(quantityToAdd));
        return toItem(item);
    }

    public StockCheckResponse check(List<Requirement> requirements) {
        List<Shortage> shortages = new ArrayList<>();
        for (Requirement requirement : requirements) {
            StockItem item = stock.findById(requirement.ingredientId()).orElseGet(() -> stock.save(
                    new StockItem(requirement.ingredientId(), displayName(requirement.name()), requirement.unit())));
            if (requirement.name() != null && !requirement.name().isBlank()) {
                item.setIngredientName(requirement.name().trim());
            }
            BigDecimal available = item.available();
            if (item.getUnit() != requirement.unit() || available.compareTo(requirement.quantity()) < 0) {
                shortages.add(new Shortage(
                        requirement.ingredientId(),
                        requirement.quantity(),
                        item.getUnit() == requirement.unit() ? available.max(BigDecimal.ZERO) : BigDecimal.ZERO,
                        requirement.unit().name()));
            }
        }
        return new StockCheckResponse(shortages.isEmpty(), shortages);
    }

    public void reserve(UUID eventId, UUID orderId, List<Requirement> requirements) {
        if (claim(eventId)) {
            return;
        }
        if (reservations.findByOrderId(orderId).isPresent()) {
            return;
        }
        InventoryReservation reservation = new InventoryReservation(UUID.randomUUID(), orderId, Instant.now());
        for (Requirement requirement : requirements) {
            StockItem item = stock.lockById(requirement.ingredientId())
                    .orElseGet(() -> stock.save(new StockItem(requirement.ingredientId(), displayName(requirement.name()), requirement.unit())));
            if (requirement.name() != null && !requirement.name().isBlank()) {
                item.setIngredientName(requirement.name().trim());
            }
            item.setQuantityReserved(item.getQuantityReserved().add(requirement.quantity()));
            reservation.getLines().add(new InventoryReservationLine(
                    UUID.randomUUID(), reservation, requirement.ingredientId(), requirement.quantity(), requirement.unit()));
        }
        reservations.save(reservation);
    }

    public void release(UUID eventId, UUID orderId) {
        if (claim(eventId)) {
            return;
        }
        reservations.findByOrderId(orderId).ifPresent(reservation -> {
            if (reservation.getStatus() != ReservationStatus.ACTIVE) {
                return;
            }
            applyDelta(reservation, false);
            reservation.setStatus(ReservationStatus.RELEASED);
            reservation.setUpdatedAt(Instant.now());
        });
    }

    public void consume(UUID eventId, UUID orderId) {
        if (claim(eventId)) {
            return;
        }
        reservations.findByOrderId(orderId).ifPresent(reservation -> {
            if (reservation.getStatus() != ReservationStatus.ACTIVE) {
                return;
            }
            applyDelta(reservation, true);
            reservation.setStatus(ReservationStatus.CONSUMED);
            reservation.setUpdatedAt(Instant.now());
        });
    }

    private void applyDelta(InventoryReservation reservation, boolean consumeOnHand) {
        for (InventoryReservationLine line : reservation.getLines()) {
            stock.lockById(line.getIngredientId()).ifPresent(item -> {
                item.setQuantityReserved(item.getQuantityReserved().subtract(line.getQuantity()).max(BigDecimal.ZERO));
                if (consumeOnHand) {
                    item.setQuantityOnHand(item.getQuantityOnHand().subtract(line.getQuantity()).max(BigDecimal.ZERO));
                }
            });
        }
    }

    private boolean claim(UUID eventId) {
        if (processedEvents.existsById(eventId)) {
            return true;
        }
        try {
            processedEvents.saveAndFlush(new ProcessedEvent(eventId, Instant.now()));
            return false;
        } catch (DataIntegrityViolationException ex) {
            return true;
        }
    }

    private InventoryItem toItem(StockItem item) {
        BigDecimal available = item.available();
        return new InventoryItem(
                item.getIngredientId(),
                item.getIngredientName(),
                item.getUnit(),
                item.getQuantityOnHand(),
                item.getQuantityReserved(),
                available,
                item.getReorderThreshold(),
                available.compareTo(item.getReorderThreshold()) <= 0);
    }

    private String displayName(String name) {
        return name == null || name.isBlank() ? "Onbekend" : name.trim();
    }

    public Unit unit(String value) {
        return Unit.valueOf(value);
    }
}
