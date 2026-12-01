package be.maaltijdboxen.orderservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.UUID;

@FeignClient(name = "delivery-service", fallbackFactory = ClientFallbacks.DeliveryFallbackFactory.class)
public interface DeliveryClient {

    @PostMapping("/internal/delivery-slots/{slotId}/availability")
    SlotAvailabilityResponse checkAvailability(@PathVariable("slotId") UUID slotId,
                                               @RequestBody SlotAvailabilityRequest request);

    record SlotAvailabilityRequest(String postalCode) {
    }

    record SlotAvailabilityResponse(boolean available) {
    }
}
