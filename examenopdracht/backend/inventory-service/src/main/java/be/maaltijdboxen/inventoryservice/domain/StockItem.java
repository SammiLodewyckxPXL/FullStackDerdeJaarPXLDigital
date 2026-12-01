package be.maaltijdboxen.inventoryservice.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
public class StockItem {

    @Id
    private UUID ingredientId;

    @Column(nullable = false)
    private String ingredientName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Unit unit;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal quantityOnHand;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal quantityReserved;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal reorderThreshold;

    protected StockItem() {
    }

    public StockItem(UUID ingredientId, String ingredientName, Unit unit) {
        this.ingredientId = ingredientId;
        this.ingredientName = ingredientName;
        this.unit = unit;
        this.quantityOnHand = BigDecimal.ZERO;
        this.quantityReserved = BigDecimal.ZERO;
        this.reorderThreshold = BigDecimal.ZERO;
    }

    public UUID getIngredientId() {
        return ingredientId;
    }

    public String getIngredientName() {
        return ingredientName;
    }

    public void setIngredientName(String ingredientName) {
        this.ingredientName = ingredientName;
    }

    public Unit getUnit() {
        return unit;
    }

    public BigDecimal getQuantityOnHand() {
        return quantityOnHand;
    }

    public void setQuantityOnHand(BigDecimal quantityOnHand) {
        this.quantityOnHand = quantityOnHand;
    }

    public BigDecimal getQuantityReserved() {
        return quantityReserved;
    }

    public void setQuantityReserved(BigDecimal quantityReserved) {
        this.quantityReserved = quantityReserved;
    }

    public BigDecimal getReorderThreshold() {
        return reorderThreshold;
    }

    public void setReorderThreshold(BigDecimal reorderThreshold) {
        this.reorderThreshold = reorderThreshold;
    }

    public BigDecimal available() {
        return quantityOnHand.subtract(quantityReserved);
    }
}
