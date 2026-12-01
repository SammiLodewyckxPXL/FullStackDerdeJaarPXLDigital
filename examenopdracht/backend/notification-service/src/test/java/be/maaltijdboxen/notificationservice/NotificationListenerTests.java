package be.maaltijdboxen.notificationservice;

import be.maaltijdboxen.notificationservice.messaging.NotificationEventListener;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
class NotificationListenerTests {

    @Autowired
    private NotificationEventListener listener;

    @Test
    void logtAlleDrieContractEventsMetEventIdEnTraceId(CapturedOutput output) {
        String confirmed = """
                {
                  "eventId": "4b2e2f42-2a71-47aa-aae5-a476315d6768",
                  "eventType": "order.confirmed",
                  "occurredAt": "2026-12-01T14:00:00Z",
                  "traceId": "9d3a8b7c5e1f4a22",
                  "data": {
                    "orderId": "ef670c22-78c7-49c5-bce7-2efc4a31a36c",
                    "customerId": "dd5729ad-46c1-4bf8-a7bd-85d3892e1b54",
                    "personCount": 2,
                    "deliverySlotId": "3a94aadc-e10a-4f8e-b5d1-3836960e0279",
                    "deliveryAddress": {
                      "recipientName": "An Voorbeeld",
                      "street": "Stationsstraat",
                      "houseNumber": "10",
                      "postalCode": "3500",
                      "city": "Hasselt"
                    },
                    "orderLines": [
                      {
                        "recipeId": "31b7b14a-39bd-4b37-8aa4-5946c5a74b90",
                        "recipeName": "Pasta pesto",
                        "recipeServings": 2
                      }
                    ]
                  }
                }
                """;
        String cancelled = """
                {
                  "eventId": "2e34e340-3ad2-4864-8aa5-a5d1cb4a5229",
                  "eventType": "order.cancelled",
                  "occurredAt": "2026-12-01T14:15:00Z",
                  "traceId": "9d3a8b7c5e1f4a22",
                  "data": {
                    "orderId": "ef670c22-78c7-49c5-bce7-2efc4a31a36c",
                    "customerId": "dd5729ad-46c1-4bf8-a7bd-85d3892e1b54",
                    "deliverySlotId": "3a94aadc-e10a-4f8e-b5d1-3836960e0279",
                    "cancelledAt": "2026-12-01T14:15:00Z"
                  }
                }
                """;
        String delivered = """
                {
                  "eventId": "5b2a753b-9924-4f86-a5c4-5c0ba7ed81a7",
                  "eventType": "delivery.status.changed",
                  "occurredAt": "2026-12-02T09:30:00Z",
                  "traceId": "33ce8efbca9a47e6",
                  "data": {
                    "orderId": "ef670c22-78c7-49c5-bce7-2efc4a31a36c",
                    "deliveryStopId": "bc9c60fc-8393-44c9-85bd-b706a9e3be85",
                    "customerId": "dd5729ad-46c1-4bf8-a7bd-85d3892e1b54",
                    "driverId": "af91770f-43d6-4fef-95a9-1d3f25f17e25",
                    "status": "DELIVERED",
                    "changedAt": "2026-12-02T09:30:00Z"
                  }
                }
                """;

        listener.onOrderConfirmed(confirmed.getBytes(StandardCharsets.UTF_8));
        listener.onOrderCancelled(cancelled.getBytes(StandardCharsets.UTF_8));
        listener.onDeliveryStatusChanged(delivered.getBytes(StandardCharsets.UTF_8));

        assertThat(output.getAll())
                .contains("ORDER_CONFIRMED", "4b2e2f42-2a71-47aa-aae5-a476315d6768", "9d3a8b7c5e1f4a22")
                .contains("ORDER_CANCELLED", "2e34e340-3ad2-4864-8aa5-a5d1cb4a5229")
                .contains("DELIVERY_STATUS_CHANGED", "5b2a753b-9924-4f86-a5c4-5c0ba7ed81a7", "DELIVERED");
    }
}
