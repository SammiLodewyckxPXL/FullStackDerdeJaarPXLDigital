package be.maaltijdboxen.inventoryservice;

import be.maaltijdboxen.inventoryservice.domain.StockItem;
import be.maaltijdboxen.inventoryservice.domain.Unit;
import be.maaltijdboxen.inventoryservice.messaging.InventoryEventListener;
import be.maaltijdboxen.inventoryservice.repo.InventoryReservationRepository;
import be.maaltijdboxen.inventoryservice.repo.ProcessedEventRepository;
import be.maaltijdboxen.inventoryservice.repo.StockItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class InventoryApiTests {

    private static final String MEDEWERKER = "11111111-1111-4111-8111-111111111111";
    private static final String KLANT = "dd5729ad-46c1-4bf8-a7bd-85d3892e1b54";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StockItemRepository stockRepository;

    @Autowired
    private InventoryReservationRepository reservationRepository;

    @Autowired
    private ProcessedEventRepository processedEventRepository;

    @Autowired
    private InventoryEventListener eventListener;

    @BeforeEach
    void setup() {
        reservationRepository.deleteAll();
        processedEventRepository.deleteAll();
        stockRepository.deleteAll();
    }

    @Test
    void medewerkerKanVoorraadBekijkenEnAanvullen() throws Exception {
        UUID ingredientId = UUID.randomUUID();
        StockItem pasta = new StockItem(ingredientId, "Pasta", Unit.g);
        pasta.setQuantityOnHand(new BigDecimal("100"));
        stockRepository.save(pasta);

        mockMvc.perform(get("/api/inventory")
                        .header("X-USER", MEDEWERKER)
                        .header("X-ROLE", "MEDEWERKER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ingredientId").value(ingredientId.toString()))
                .andExpect(jsonPath("$[0].availableQuantity").value(100));

        mockMvc.perform(patch("/api/inventory/" + ingredientId)
                        .header("X-USER", MEDEWERKER)
                        .header("X-ROLE", "MEDEWERKER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantityToAdd\": 150}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantityOnHand").value(250))
                .andExpect(jsonPath("$.availableQuantity").value(250));
    }

    @Test
    void klantMagGeenVoorraadBekijkenOfAanvullen() throws Exception {
        mockMvc.perform(get("/api/inventory")
                        .header("X-USER", KLANT)
                        .header("X-ROLE", "KLANT"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(patch("/api/inventory/" + UUID.randomUUID())
                        .header("X-USER", KLANT)
                        .header("X-ROLE", "KLANT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void internalCheckControleertBeschikbaarheidZonderTeReserveren() throws Exception {
        UUID ingredientId = UUID.randomUUID();
        StockItem item = new StockItem(ingredientId, "Pasta", Unit.g);
        item.setQuantityOnHand(new BigDecimal("500"));
        stockRepository.save(item);

        mockMvc.perform(post("/internal/inventory/check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "requirements": [
                                    {"ingredientId": "%s", "quantity": 200, "unit": "g", "name": "Pasta"}
                                  ]
                                }
                                """.formatted(ingredientId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.shortages").isEmpty());

        mockMvc.perform(post("/internal/inventory/check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "requirements": [
                                    {"ingredientId": "%s", "quantity": 600, "unit": "g", "name": "Pasta"}
                                  ]
                                }
                                """.formatted(ingredientId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.shortages[0].requested").value(600))
                .andExpect(jsonPath("$.shortages[0].available").value(500));

        assertThat(stockRepository.findById(ingredientId).orElseThrow().getQuantityReserved()).isEqualByComparingTo("0");
    }

    @Test
    void eventsReserverenVrijgevenEnVerbruikenIdempotent() {
        UUID ingredientId = UUID.randomUUID();
        StockItem item = new StockItem(ingredientId, "Pasta", Unit.g);
        item.setQuantityOnHand(new BigDecimal("500"));
        stockRepository.save(item);

        UUID orderId = UUID.randomUUID();
        UUID confirmEventId = UUID.randomUUID();
        String confirmedPayload = """
                {
                  "eventId": "%s",
                  "eventType": "order.confirmed",
                  "occurredAt": "2026-12-01T14:00:00Z",
                  "traceId": "abc123",
                  "data": {
                    "orderId": "%s",
                    "ingredientRequirements": [
                      {"ingredientId": "%s", "name": "Pasta", "quantity": 200, "unit": "g"}
                    ]
                  }
                }
                """.formatted(confirmEventId, orderId, ingredientId);

        eventListener.onOrderConfirmed(confirmedPayload.getBytes(StandardCharsets.UTF_8));
        eventListener.onOrderConfirmed(confirmedPayload.getBytes(StandardCharsets.UTF_8));

        StockItem afterReserve = stockRepository.findById(ingredientId).orElseThrow();
        assertThat(afterReserve.getQuantityReserved()).isEqualByComparingTo("200");
        assertThat(afterReserve.getQuantityOnHand()).isEqualByComparingTo("500");

        UUID cancelEventId = UUID.randomUUID();
        String cancelledPayload = """
                {
                  "eventId": "%s",
                  "eventType": "order.cancelled",
                  "occurredAt": "2026-12-01T14:15:00Z",
                  "data": {
                    "orderId": "%s"
                  }
                }
                """.formatted(cancelEventId, orderId);

        eventListener.onOrderCancelled(cancelledPayload.getBytes(StandardCharsets.UTF_8));
        eventListener.onOrderCancelled(cancelledPayload.getBytes(StandardCharsets.UTF_8));

        StockItem afterRelease = stockRepository.findById(ingredientId).orElseThrow();
        assertThat(afterRelease.getQuantityReserved()).isEqualByComparingTo("0");
        assertThat(afterRelease.getQuantityOnHand()).isEqualByComparingTo("500");

        UUID orderId2 = UUID.randomUUID();
        eventListener.onOrderConfirmed("""
                {
                  "eventId": "%s",
                  "eventType": "order.confirmed",
                  "occurredAt": "2026-12-01T14:20:00Z",
                  "data": {
                    "orderId": "%s",
                    "ingredientRequirements": [
                      {"ingredientId": "%s", "name": "Pasta", "quantity": 150, "unit": "g"}
                    ]
                  }
                }
                """.formatted(UUID.randomUUID(), orderId2, ingredientId).getBytes(StandardCharsets.UTF_8));

        String deliveredPayload = """
                {
                  "eventId": "%s",
                  "eventType": "delivery.status.changed",
                  "occurredAt": "2026-12-02T09:30:00Z",
                  "data": {
                    "orderId": "%s",
                    "status": "DELIVERED"
                  }
                }
                """.formatted(UUID.randomUUID(), orderId2);
        eventListener.onDeliveryStatusChanged(deliveredPayload.getBytes(StandardCharsets.UTF_8));
        eventListener.onDeliveryStatusChanged(deliveredPayload.getBytes(StandardCharsets.UTF_8));

        StockItem afterConsume = stockRepository.findById(ingredientId).orElseThrow();
        assertThat(afterConsume.getQuantityReserved()).isEqualByComparingTo("0");
        assertThat(afterConsume.getQuantityOnHand()).isEqualByComparingTo("350");
    }
}
