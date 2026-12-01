package be.maaltijdboxen.deliveryservice.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "delivery_slots")
public class DeliverySlot {

    @Id
    private UUID id;

    @Column(name = "delivery_date", nullable = false)
    private LocalDate deliveryDate;

    @Column(name = "starts_at", nullable = false)
    private LocalTime startsAt;

    @Column(name = "ends_at", nullable = false)
    private LocalTime endsAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "delivery_slot_postal_codes", joinColumns = @JoinColumn(name = "delivery_slot_id"))
    @Column(name = "postal_code", nullable = false)
    private Set<String> postalCodes = new HashSet<>();

    @Column(nullable = false)
    private int capacity;

    protected DeliverySlot() {
    }

    public DeliverySlot(UUID id, LocalDate deliveryDate, LocalTime startsAt, LocalTime endsAt,
                        Set<String> postalCodes, int capacity) {
        this.id = id;
        this.deliveryDate = deliveryDate;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.postalCodes = postalCodes == null ? new HashSet<>() : new HashSet<>(postalCodes);
        this.capacity = capacity;
    }

    public UUID getId() {
        return id;
    }

    public LocalDate getDeliveryDate() {
        return deliveryDate;
    }

    public LocalTime getStartsAt() {
        return startsAt;
    }

    public LocalTime getEndsAt() {
        return endsAt;
    }

    public Set<String> getPostalCodes() {
        return postalCodes;
    }

    public int getCapacity() {
        return capacity;
    }
}
