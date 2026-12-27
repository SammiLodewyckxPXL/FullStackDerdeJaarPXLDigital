package be.maaltijdboxen.deliveryservice;

import be.maaltijdboxen.deliveryservice.domain.DeliverySlot;
import be.maaltijdboxen.deliveryservice.domain.DeliveryStop;
import be.maaltijdboxen.deliveryservice.domain.DeliveryStopStatus;
import be.maaltijdboxen.deliveryservice.messaging.DeliveryEventListener;
import be.maaltijdboxen.deliveryservice.messaging.DeliveryOutboxPublisher;
import be.maaltijdboxen.deliveryservice.repo.DeliveryOutboxEventRepository;
import be.maaltijdboxen.deliveryservice.repo.DeliveryRunRepository;
import be.maaltijdboxen.deliveryservice.repo.DeliverySlotRepository;
import be.maaltijdboxen.deliveryservice.repo.DeliveryStopRepository;
import be.maaltijdboxen.deliveryservice.repo.ProcessedEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "delivery.outbox.poll-delay-ms=3600000")
@AutoConfigureMockMvc
class DeliveryApiTests {

    private static final String KLANT = "dd5729ad-46c1-4bf8-a7bd-85d3892e1b54";
    private static final String CHAUFFEUR = "af91770f-43d6-4fef-95a9-1d3f25f17e25";
    private static final String ANDERE_CHAUFFEUR = "99999999-9999-4999-8999-999999999999";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DeliverySlotRepository slotRepository;

    @Autowired
    private DeliveryRunRepository runRepository;

    @Autowired
    private DeliveryStopRepository stopRepository;

    @Autowired
    private ProcessedEventRepository processedEventRepository;

    @Autowired
    private DeliveryOutboxEventRepository outboxEventRepository;

    @Autowired
    private DeliveryOutboxPublisher outboxPublisher;

    @Autowired
    private DeliveryEventListener eventListener;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @BeforeEach
    void setup() {
        runRepository.deleteAll();
        processedEventRepository.deleteAll();
        outboxEventRepository.deleteAll();
        slotRepository.deleteAll();
    }

    @Test
    void klantZietBeschikbareSlotsEnInterneCheckWerkt() throws Exception {
        UUID slotId = UUID.randomUUID();
        LocalDate date = LocalDate.of(2026, 12, 3);
        slotRepository.save(new DeliverySlot(slotId, date, LocalTime.of(17, 0), LocalTime.of(19, 0),
                Set.of("3500", "3501"), 1));

        mockMvc.perform(get("/api/deliveries/slots")
                        .param("postalCode", "3500")
                        .param("date", date.toString())
                        .header("X-USER", KLANT)
                        .header("X-ROLE", "KLANT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(slotId.toString()))
                .andExpect(jsonPath("$[0].startsAt").value("17:00"))
                .andExpect(jsonPath("$[0].availableCapacity").value(1));

        mockMvc.perform(post("/internal/delivery-slots/" + slotId + "/availability")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"postalCode\":\"3500\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true));

        mockMvc.perform(post("/internal/delivery-slots/" + slotId + "/availability")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"postalCode\":\"9999\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));
    }

    @Test
    void orderEventsPlannenEnAnnulerenStopEnChauffeurWerktStatusBij() throws Exception {
        UUID slotId = UUID.randomUUID();
        LocalDate date = LocalDate.of(2026, 12, 3);
        slotRepository.save(new DeliverySlot(slotId, date, LocalTime.of(17, 0), LocalTime.of(19, 0),
                Set.of("3500"), 1));

        UUID orderId = UUID.randomUUID();
        String confirmedPayload = """
                {
                  "eventId": "%s",
                  "eventType": "order.confirmed",
                  "occurredAt": "2026-12-01T14:00:00Z",
                  "data": {
                    "orderId": "%s",
                    "customerId": "%s",
                    "deliverySlotId": "%s",
                    "deliveryAddress": {
                      "recipientName": "An Voorbeeld",
                      "street": "Stationsstraat",
                      "houseNumber": "10",
                      "postalCode": "3500",
                      "city": "Hasselt"
                    }
                  }
                }
                """.formatted(UUID.randomUUID(), orderId, KLANT, slotId);

        eventListener.onOrderConfirmed(confirmedPayload.getBytes(StandardCharsets.UTF_8));
        eventListener.onOrderConfirmed(confirmedPayload.getBytes(StandardCharsets.UTF_8));

        // Capacity is now 0
        mockMvc.perform(post("/internal/delivery-slots/" + slotId + "/availability")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"postalCode\":\"3500\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));

        DeliveryStop stop = stopRepository.findByOrderId(orderId).orElseThrow();

        // Chauffeur sees run & stop
        mockMvc.perform(get("/api/deliveries")
                        .header("X-USER", CHAUFFEUR)
                        .header("X-ROLE", "CHAUFFEUR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].stops[0].id").value(stop.getId().toString()))
                .andExpect(jsonPath("$[0].stops[0].status").value("PLANNED"));

        // Cannot jump directly from PLANNED to DELIVERED
        mockMvc.perform(patch("/api/deliveries/" + stop.getId() + "/status")
                        .header("X-USER", CHAUFFEUR)
                        .header("X-ROLE", "CHAUFFEUR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DELIVERED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));

        // Other driver forbidden
        mockMvc.perform(patch("/api/deliveries/" + stop.getId() + "/status")
                        .header("X-USER", ANDERE_CHAUFFEUR)
                        .header("X-ROLE", "CHAUFFEUR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_DELIVERY\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        // PLANNED -> IN_DELIVERY -> DELIVERED
        mockMvc.perform(patch("/api/deliveries/" + stop.getId() + "/status")
                        .header("X-USER", CHAUFFEUR)
                        .header("X-ROLE", "CHAUFFEUR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_DELIVERY\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_DELIVERY"));

        mockMvc.perform(patch("/api/deliveries/" + stop.getId() + "/status")
                        .header("X-USER", CHAUFFEUR)
                        .header("X-ROLE", "CHAUFFEUR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DELIVERED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"));

        verify(rabbitTemplate, times(2)).send(eq("mealbox.events"), eq("delivery.status.changed"), any(Message.class));

        // Second order cancelled -> capacity freed again
        UUID orderId2 = UUID.randomUUID();
        UUID slotId2 = UUID.randomUUID();
        slotRepository.save(new DeliverySlot(slotId2, date, LocalTime.of(19, 0), LocalTime.of(21, 0),
                Set.of("3500"), 1));
        eventListener.onOrderConfirmed("""
                {
                  "eventId": "%s",
                  "data": {
                    "orderId": "%s",
                    "customerId": "%s",
                    "deliverySlotId": "%s",
                    "deliveryAddress": {
                      "recipientName": "An Voorbeeld",
                      "street": "Stationsstraat",
                      "houseNumber": "10",
                      "postalCode": "3500",
                      "city": "Hasselt"
                    }
                  }
                }
                """.formatted(UUID.randomUUID(), orderId2, KLANT, slotId2).getBytes(StandardCharsets.UTF_8));
        eventListener.onOrderCancelled("""
                {
                  "eventId": "%s",
                  "data": {
                    "orderId": "%s"
                  }
                }
                """.formatted(UUID.randomUUID(), orderId2).getBytes(StandardCharsets.UTF_8));

        assertThat(stopRepository.findByOrderId(orderId2).orElseThrow().getStatus())
                .isEqualTo(DeliveryStopStatus.CANCELLED);
        mockMvc.perform(post("/internal/delivery-slots/" + slotId2 + "/availability")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"postalCode\":\"3500\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    void rollenWordenAfgedwongen() throws Exception {
        mockMvc.perform(get("/api/deliveries/slots")
                        .param("postalCode", "3500")
                        .param("date", "2026-12-03")
                        .header("X-USER", CHAUFFEUR)
                        .header("X-ROLE", "CHAUFFEUR"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/deliveries")
                        .header("X-USER", KLANT)
                        .header("X-ROLE", "KLANT"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void leverstatusEventBlijftInOutboxAlsRabbitMqNietBeschikbaarIs() throws Exception {
        UUID slotId = UUID.randomUUID();
        slotRepository.save(new DeliverySlot(slotId, LocalDate.of(2026, 12, 3),
                LocalTime.of(17, 0), LocalTime.of(19, 0), Set.of("3500"), 1));
        UUID orderId = UUID.randomUUID();
        eventListener.onOrderConfirmed("""
                {
                  "eventId": "%s",
                  "data": {
                    "orderId": "%s",
                    "customerId": "%s",
                    "deliverySlotId": "%s",
                    "deliveryAddress": {
                      "recipientName": "An Voorbeeld",
                      "street": "Stationsstraat",
                      "houseNumber": "10",
                      "postalCode": "3500",
                      "city": "Hasselt"
                    }
                  }
                }
                """.formatted(UUID.randomUUID(), orderId, KLANT, slotId).getBytes(StandardCharsets.UTF_8));
        DeliveryStop stop = stopRepository.findByOrderId(orderId).orElseThrow();
        doThrow(new AmqpException("RabbitMQ tijdelijk niet bereikbaar"))
                .when(rabbitTemplate).send(eq("mealbox.events"), eq("delivery.status.changed"), any(Message.class));

        mockMvc.perform(patch("/api/deliveries/" + stop.getId() + "/status")
                        .header("X-USER", CHAUFFEUR)
                        .header("X-ROLE", "CHAUFFEUR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_DELIVERY\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_DELIVERY"));

        var pendingEvent = outboxEventRepository.findAll().stream().findFirst().orElseThrow();
        assertThat(pendingEvent.getEventType()).isEqualTo("delivery.status.changed");
        assertThat(pendingEvent.getPublishedAt()).isNull();
        assertThat(pendingEvent.getAttempts()).isEqualTo(1);

        reset(rabbitTemplate);
        outboxPublisher.publishPending();

        var retriedEvent = outboxEventRepository.findById(pendingEvent.getEventId()).orElseThrow();
        assertThat(retriedEvent.getPublishedAt()).isNotNull();
        assertThat(retriedEvent.getAttempts()).isEqualTo(1);
    }
}
