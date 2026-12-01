package be.maaltijdboxen.deliveryservice.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "delivery_stops")
public class DeliveryStop {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "delivery_run_id", nullable = false)
    private DeliveryRun deliveryRun;

    @Column(name = "order_id", nullable = false, unique = true)
    private UUID orderId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Embedded
    private DeliveryAddress deliveryAddress;

    @Column(nullable = false)
    private int position;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DeliveryStopStatus status;

    protected DeliveryStop() {
    }

    public DeliveryStop(UUID id, UUID orderId, UUID customerId, DeliveryAddress deliveryAddress, int position) {
        this.id = id;
        this.orderId = orderId;
        this.customerId = customerId;
        this.deliveryAddress = deliveryAddress;
        this.position = position;
        this.status = DeliveryStopStatus.PLANNED;
    }

    void assignTo(DeliveryRun deliveryRun) {
        this.deliveryRun = deliveryRun;
    }

    public UUID getId() {
        return id;
    }

    public DeliveryRun getDeliveryRun() {
        return deliveryRun;
    }

    public UUID getOrderId() {
        return orderId;
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public DeliveryAddress getDeliveryAddress() {
        return deliveryAddress;
    }

    public int getPosition() {
        return position;
    }

    public DeliveryStopStatus getStatus() {
        return status;
    }

    public void setStatus(DeliveryStopStatus status) {
        this.status = status;
    }
}
