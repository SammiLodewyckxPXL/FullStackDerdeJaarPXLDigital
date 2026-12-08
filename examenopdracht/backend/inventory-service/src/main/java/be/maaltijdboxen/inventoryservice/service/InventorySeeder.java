package be.maaltijdboxen.inventoryservice.service;

import be.maaltijdboxen.inventoryservice.domain.StockItem;
import be.maaltijdboxen.inventoryservice.domain.Unit;
import be.maaltijdboxen.inventoryservice.repo.StockItemRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "inventory.seed.enabled", havingValue = "true", matchIfMissing = true)
public class InventorySeeder implements ApplicationRunner {

    private final StockItemRepository stock;

    public InventorySeeder(StockItemRepository stock) {
        this.stock = stock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<SeedStock> items = List.of(
                new SeedStock("ab41d04d-18dd-4b7f-bfee-bf37b5f0619f", "Pasta", Unit.g, "1200", "1500"),
                new SeedStock("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb", "Basilicum", Unit.g, "1000", "200"),
                new SeedStock("cccccccc-cccc-4ccc-8ccc-cccccccccccc", "Pijnboompitten", Unit.g, "1000", "200"),
                new SeedStock("dddddddd-dddd-4ddd-8ddd-dddddddddddd", "Arborio rijst", Unit.g, "2400", "500"),
                new SeedStock("eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee", "Champignons", Unit.g, "2500", "500"),
                new SeedStock("ffffffff-ffff-4fff-8fff-ffffffffffff", "Parmesan", Unit.g, "1000", "200"),
                new SeedStock("11111111-2222-4333-8444-555555555555", "Zalmfilet", Unit.g, "600", "800"),
                new SeedStock("22222222-3333-4444-8555-666666666666", "Komkommer", Unit.stuk, "30", "5"),
                new SeedStock("33333333-4444-4555-8666-777777777777", "Citroen", Unit.stuk, "30", "5"),
                new SeedStock("44444444-5555-4666-8777-888888888888", "Broccoli", Unit.g, "3000", "600"),
                new SeedStock("55555555-6666-4777-8888-999999999999", "Kokosmelk", Unit.ml, "4000", "800"),
                new SeedStock("66666666-7777-4888-8999-aaaaaaaaaaaa", "Courgette", Unit.stuk, "25", "5"),
                new SeedStock("77777777-8888-4999-8aaa-bbbbbbbbbbbb", "Kipfilet", Unit.g, "3500", "700"),
                new SeedStock("88888888-9999-4aaa-8bbb-cccccccccccc", "Krieltjes", Unit.g, "4000", "800"),
                new SeedStock("99999999-aaaa-4bbb-8ccc-dddddddddddd", "Rozemarijn", Unit.g, "200", "30"),
                new SeedStock("aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee", "Pompoen", Unit.g, "3000", "600"),
                new SeedStock("bbbbbbbb-cccc-4ddd-8eee-ffffffffffff", "Appel", Unit.stuk, "25", "5"),
                new SeedStock("cccccccc-dddd-4eee-8fff-000000000000", "Pompoenzaden", Unit.g, "600", "100")
        );

        for (SeedStock entry : items) {
            UUID ingredientId = UUID.fromString(entry.id());
            StockItem item = stock.findById(ingredientId).orElse(null);
            if (item == null) {
                item = new StockItem(ingredientId, entry.name(), entry.unit());
                item.setQuantityOnHand(new BigDecimal(entry.onHand()));
                item.setReorderThreshold(new BigDecimal(entry.threshold()));
                stock.save(item);
                continue;
            }
            if (item.getQuantityOnHand().compareTo(item.getReorderThreshold()) < 0
                    || item.available().compareTo(BigDecimal.ZERO) <= 0) {
                item.setQuantityOnHand(new BigDecimal(entry.onHand()));
            }
        }
    }

    private record SeedStock(String id, String name, Unit unit, String onHand, String threshold) {
    }
}
