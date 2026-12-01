package be.maaltijdboxen.orderservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@FeignClient(name = "inventory-service", fallbackFactory = ClientFallbacks.InventoryFallbackFactory.class)
public interface InventoryClient {

    @PostMapping("/internal/inventory/check")
    StockCheckResponse check(@RequestBody StockCheckRequest request);

    record Requirement(UUID ingredientId, BigDecimal quantity, String unit, String name) {
    }

    record StockCheckRequest(List<Requirement> requirements) {
    }

    record Shortage(UUID ingredientId, BigDecimal requested, BigDecimal available, String unit) {
    }

    record StockCheckResponse(boolean available, List<Shortage> shortages) {
    }
}
