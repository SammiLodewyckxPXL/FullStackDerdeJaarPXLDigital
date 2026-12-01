package be.maaltijdboxen.deliveryservice.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "delivery_runs")
public class DeliveryRun {

    @Id
    private UUID id;

    @Column(name = "delivery_slot_id", nullable = false)
    private UUID deliverySlotId;

    @Column(name = "driver_id", nullable = false)
    private UUID driverId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DeliveryRunStatus status;

    @OneToMany(mappedBy = "deliveryRun", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<DeliveryStop> stops = new ArrayList<>();

    protected DeliveryRun() {
    }

    public DeliveryRun(UUID id, UUID deliverySlotId, UUID driverId) {
        this.id = id;
        this.deliverySlotId = deliverySlotId;
        this.driverId = driverId;
        this.status = DeliveryRunStatus.PLANNED;
    }

    public void addStop(DeliveryStop stop) {
        stop.assignTo(this);
        this.stops.add(stop);
    }

    public UUID getId() {
        return id;
    }

    public UUID getDeliverySlotId() {
        return deliverySlotId;
    }

    public UUID getDriverId() {
        return driverId;
    }

    public DeliveryRunStatus getStatus() {
        return status;
    }

    public void setStatus(DeliveryRunStatus status) {
        this.status = status;
    }

    public List<DeliveryStop> getStops() {
        return stops;
    }
}
