package be.maaltijdboxen.orderservice;

import be.maaltijdboxen.orderservice.api.ApiException;
import be.maaltijdboxen.orderservice.client.DeliveryClient;
import be.maaltijdboxen.orderservice.client.DeliveryClient.SlotAvailabilityResponse;
import be.maaltijdboxen.orderservice.client.InventoryClient;
import be.maaltijdboxen.orderservice.client.InventoryClient.Shortage;
import be.maaltijdboxen.orderservice.client.InventoryClient.StockCheckRequest;
import be.maaltijdboxen.orderservice.client.InventoryClient.StockCheckResponse;
import be.maaltijdboxen.orderservice.client.RecipeClient;
import be.maaltijdboxen.orderservice.client.RecipeClient.RecipeDetails;
import be.maaltijdboxen.orderservice.client.RecipeClient.RecipeIngredientDetails;
import be.maaltijdboxen.orderservice.domain.Order;
import be.maaltijdboxen.orderservice.domain.OrderStatus;
import be.maaltijdboxen.orderservice.domain.OutboxEvent;
import be.maaltijdboxen.orderservice.messaging.OrderEventListener;
import be.maaltijdboxen.orderservice.repo.OrderRepository;
import be.maaltijdboxen.orderservice.repo.OutboxEventRepository;
import be.maaltijdboxen.orderservice.repo.ProcessedEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OrderApiTests {

    private static final String KLANT = "dd5729ad-46c1-4bf8-a7bd-85d3892e1b54";
    private static final String ANDERE_KLANT = "22222222-2222-4222-8222-222222222222";
    private static final String MEDEWERKER = "11111111-1111-4111-8111-111111111111";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private ProcessedEventRepository processedEventRepository;

    @Autowired
    private OrderEventListener orderEventListener;

    @Autowired
    private JsonMapper jsonMapper;

    @MockitoBean
    private RecipeClient recipeClient;

    @MockitoBean
    private InventoryClient inventoryClient;

    @MockitoBean
    private DeliveryClient deliveryClient;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @BeforeEach
    void setup() {
        outboxEventRepository.deleteAll();
        processedEventRepository.deleteAll();
        orderRepository.deleteAll();
    }

    @Test
    void klantKanBestellingPlaatsenEnEigenBestellingenOpvolgen() throws Exception {
        UUID recipe1 = UUID.randomUUID();
        UUID recipe2 = UUID.randomUUID();
        UUID sharedIngredient = UUID.randomUUID();
        UUID slotId = UUID.randomUUID();

        when(recipeClient.getRecipe(recipe1)).thenReturn(new RecipeDetails(
                recipe1, "Pasta pesto", 2,
                List.of(new RecipeIngredientDetails(sharedIngredient, "Pasta", new BigDecimal("200"), "g"))));
        when(recipeClient.getRecipe(recipe2)).thenReturn(new RecipeDetails(
                recipe2, "Pasta tomaat", 2,
                List.of(new RecipeIngredientDetails(sharedIngredient, "Pasta", new BigDecimal("150"), "g"))));
        when(inventoryClient.check(any(StockCheckRequest.class)))
                .thenReturn(new StockCheckResponse(true, List.of()));
        when(deliveryClient.checkAvailability(eq(slotId), any()))
                .thenReturn(new SlotAvailabilityResponse(true));

        String body = orderBody(List.of(recipe1, recipe2), 4, slotId);

        String response = mockMvc.perform(post("/api/orders")
                        .header("X-USER", KLANT)
                        .header("X-ROLE", "KLANT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.customerId").value(KLANT))
                .andExpect(jsonPath("$.personCount").value(4))
                .andExpect(jsonPath("$.orderLines.length()").value(2))
                .andReturn().getResponse().getContentAsString();

        String orderId = jsonMapper.readTree(response).path("id").asString();

        List<OutboxEvent> events = outboxEventRepository.findAll();
        assertThat(events).hasSize(1);
        assertThat(events.getFirst().getEventType()).isEqualTo("order.confirmed");
        JsonNode eventData = jsonMapper.readTree(events.getFirst().getPayload()).path("data");
        assertThat(eventData.path("ingredientRequirements").get(0).path("quantity").asInt()).isEqualTo(700);
        verify(rabbitTemplate, atLeastOnce()).send(eq("mealbox.events"), eq("order.confirmed"), any(Message.class));

        mockMvc.perform(get("/api/orders")
                        .header("X-USER", KLANT)
                        .header("X-ROLE", "KLANT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(orderId));

        mockMvc.perform(get("/api/orders/" + orderId)
                        .header("X-USER", ANDERE_KLANT)
                        .header("X-ROLE", "KLANT"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    void onvoldoendeVoorraadOfVolSlotGeeft409() throws Exception {
        UUID recipeId = UUID.randomUUID();
        UUID ingredientId = UUID.randomUUID();
        UUID slotId = UUID.randomUUID();

        when(recipeClient.getRecipe(recipeId)).thenReturn(new RecipeDetails(
                recipeId, "Pasta pesto", 2,
                List.of(new RecipeIngredientDetails(ingredientId, "Pasta", new BigDecimal("200"), "g"))));
        when(inventoryClient.check(any()))
                .thenReturn(new StockCheckResponse(false, List.of(
                        new Shortage(ingredientId, new BigDecimal("200"), new BigDecimal("50"), "g"))));

        mockMvc.perform(post("/api/orders")
                        .header("X-USER", KLANT)
                        .header("X-ROLE", "KLANT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(List.of(recipeId), 2, slotId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));

        when(inventoryClient.check(any())).thenReturn(new StockCheckResponse(true, List.of()));
        when(deliveryClient.checkAvailability(eq(slotId), any()))
                .thenReturn(new SlotAvailabilityResponse(false));

        mockMvc.perform(post("/api/orders")
                        .header("X-USER", KLANT)
                        .header("X-ROLE", "KLANT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(List.of(recipeId), 2, slotId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DELIVERY_SLOT_FULL"));

        assertThat(orderRepository.count()).isZero();
    }

    @Test
    void onbeschikbareDependencyGeeft503EnDuplicaatReceptGeeft400() throws Exception {
        UUID recipeId = UUID.randomUUID();
        UUID slotId = UUID.randomUUID();

        mockMvc.perform(post("/api/orders")
                        .header("X-USER", KLANT)
                        .header("X-ROLE", "KLANT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(List.of(recipeId, recipeId), 2, slotId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        when(recipeClient.getRecipe(recipeId)).thenThrow(new ApiException(
                HttpStatus.SERVICE_UNAVAILABLE, "DEPENDENCY_UNAVAILABLE", "recipe-service down"));

        mockMvc.perform(post("/api/orders")
                        .header("X-USER", KLANT)
                        .header("X-ROLE", "KLANT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(List.of(recipeId), 2, slotId)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("DEPENDENCY_UNAVAILABLE"));
    }

    @Test
    void klantKanBestellingAnnulerenVoorLeveringEnStatusWordtBijgewerktDoorDeliveryEvent() throws Exception {
        UUID recipeId = UUID.randomUUID();
        UUID ingredientId = UUID.randomUUID();
        UUID slotId = UUID.randomUUID();

        when(recipeClient.getRecipe(recipeId)).thenReturn(new RecipeDetails(
                recipeId, "Pasta pesto", 2,
                List.of(new RecipeIngredientDetails(ingredientId, "Pasta", new BigDecimal("200"), "g"))));
        when(inventoryClient.check(any())).thenReturn(new StockCheckResponse(true, List.of()));
        when(deliveryClient.checkAvailability(eq(slotId), any())).thenReturn(new SlotAvailabilityResponse(true));

        String created = mockMvc.perform(post("/api/orders")
                        .header("X-USER", KLANT)
                        .header("X-ROLE", "KLANT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(List.of(recipeId), 2, slotId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String orderId = jsonMapper.readTree(created).path("id").asString();

        mockMvc.perform(patch("/api/orders/" + orderId + "/cancel")
                        .header("X-USER", KLANT)
                        .header("X-ROLE", "KLANT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        assertThat(outboxEventRepository.findAll())
                .extracting(OutboxEvent::getEventType)
                .containsExactlyInAnyOrder("order.confirmed", "order.cancelled");

        // Second order transitions to IN_DELIVERY and cannot be cancelled
        String created2 = mockMvc.perform(post("/api/orders")
                        .header("X-USER", KLANT)
                        .header("X-ROLE", "KLANT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(List.of(recipeId), 2, slotId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String orderId2 = jsonMapper.readTree(created2).path("id").asString();

        String inDeliveryEvent = """
                {
                  "eventId": "%s",
                  "eventType": "delivery.status.changed",
                  "occurredAt": "2026-12-02T09:00:00Z",
                  "data": {
                    "orderId": "%s",
                    "status": "IN_DELIVERY",
                    "changedAt": "2026-12-02T09:00:00Z"
                  }
                }
                """.formatted(UUID.randomUUID(), orderId2);
        orderEventListener.onDeliveryStatusChanged(inDeliveryEvent.getBytes(StandardCharsets.UTF_8));
        orderEventListener.onDeliveryStatusChanged(inDeliveryEvent.getBytes(StandardCharsets.UTF_8));

        Order updated = orderRepository.findById(UUID.fromString(orderId2)).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(OrderStatus.IN_DELIVERY);

        mockMvc.perform(patch("/api/orders/" + orderId2 + "/cancel")
                        .header("X-USER", KLANT)
                        .header("X-ROLE", "KLANT"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CANCELLATION_NOT_ALLOWED"));
    }

    @Test
    void medewerkerMagGeenOrdersOpvragen() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .header("X-USER", MEDEWERKER)
                        .header("X-ROLE", "MEDEWERKER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    private String orderBody(List<UUID> recipeIds, int personCount, UUID slotId) {
        String ids = recipeIds.stream().map(id -> "\"" + id + "\"").reduce((a, b) -> a + "," + b).orElse("");
        return """
                {
                  "recipeIds": [%s],
                  "personCount": %d,
                  "deliverySlotId": "%s",
                  "deliveryAddress": {
                    "recipientName": "An Voorbeeld",
                    "street": "Stationsstraat",
                    "houseNumber": "10",
                    "postalCode": "3500",
                    "city": "Hasselt"
                  }
                }
                """.formatted(ids, personCount, slotId);
    }
}
