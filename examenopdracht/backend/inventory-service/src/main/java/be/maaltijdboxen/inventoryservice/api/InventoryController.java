package be.maaltijdboxen.inventoryservice.api;

import be.maaltijdboxen.inventoryservice.api.InventoryDtos.InventoryItem;
import be.maaltijdboxen.inventoryservice.api.InventoryDtos.RestockRequest;
import be.maaltijdboxen.inventoryservice.api.InventoryDtos.StockCheckRequest;
import be.maaltijdboxen.inventoryservice.api.InventoryDtos.StockCheckResponse;
import be.maaltijdboxen.inventoryservice.security.RequireRole;
import be.maaltijdboxen.inventoryservice.security.Role;
import be.maaltijdboxen.inventoryservice.security.UserContextHolder;
import be.maaltijdboxen.inventoryservice.service.InventoryApplicationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class InventoryController {

    private final InventoryApplicationService inventory;

    public InventoryController(InventoryApplicationService inventory) {
        this.inventory = inventory;
    }

    @GetMapping("/api/inventory")
    @RequireRole(Role.MEDEWERKER)
    public List<InventoryItem> list(@RequestParam(defaultValue = "false") boolean lowStockOnly) {
        UserContextHolder.require(Role.MEDEWERKER);
        return inventory.list(lowStockOnly);
    }

    @PatchMapping("/api/inventory/{ingredientId}")
    @RequireRole(Role.MEDEWERKER)
    public InventoryItem restock(@PathVariable UUID ingredientId, @Valid @RequestBody RestockRequest request) {
        UserContextHolder.require(Role.MEDEWERKER);
        return inventory.restock(ingredientId, request.quantityToAdd());
    }

    @PostMapping("/internal/inventory/check")
    public StockCheckResponse check(@Valid @RequestBody StockCheckRequest request) {
        return inventory.check(request.requirements());
    }
}
