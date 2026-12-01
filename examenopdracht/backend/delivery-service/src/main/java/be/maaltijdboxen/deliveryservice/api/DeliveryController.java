package be.maaltijdboxen.deliveryservice.api;

import be.maaltijdboxen.deliveryservice.api.DeliveryDtos.DeliveryRunResponse;
import be.maaltijdboxen.deliveryservice.api.DeliveryDtos.DeliverySlotResponse;
import be.maaltijdboxen.deliveryservice.api.DeliveryDtos.DeliveryStatusUpdate;
import be.maaltijdboxen.deliveryservice.api.DeliveryDtos.DeliveryStopResponse;
import be.maaltijdboxen.deliveryservice.api.DeliveryDtos.SlotAvailabilityRequest;
import be.maaltijdboxen.deliveryservice.api.DeliveryDtos.SlotAvailabilityResponse;
import be.maaltijdboxen.deliveryservice.security.RequireRole;
import be.maaltijdboxen.deliveryservice.security.Role;
import be.maaltijdboxen.deliveryservice.security.UserContextHolder;
import be.maaltijdboxen.deliveryservice.service.DeliveryApplicationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
public class DeliveryController {

    private final DeliveryApplicationService deliveries;

    public DeliveryController(DeliveryApplicationService deliveries) {
        this.deliveries = deliveries;
    }

    @GetMapping("/api/deliveries/slots")
    @RequireRole(Role.KLANT)
    public List<DeliverySlotResponse> slots(@RequestParam String postalCode, @RequestParam LocalDate date) {
        UserContextHolder.require(Role.KLANT);
        return deliveries.availableSlots(postalCode, date);
    }

    @GetMapping("/api/deliveries")
    @RequireRole(Role.CHAUFFEUR)
    public List<DeliveryRunResponse> myRuns() {
        UserContextHolder.require(Role.CHAUFFEUR);
        return deliveries.runsForDriver(UserContextHolder.get().userId());
    }

    @PatchMapping("/api/deliveries/{deliveryStopId}/status")
    @RequireRole(Role.CHAUFFEUR)
    public DeliveryStopResponse updateStatus(@PathVariable UUID deliveryStopId,
                                             @Valid @RequestBody DeliveryStatusUpdate request) {
        UserContextHolder.require(Role.CHAUFFEUR);
        return deliveries.updateStopStatus(deliveryStopId, UserContextHolder.get().userId(), request.status());
    }

    @PostMapping("/internal/delivery-slots/{slotId}/availability")
    public SlotAvailabilityResponse checkAvailability(@PathVariable UUID slotId,
                                                      @Valid @RequestBody SlotAvailabilityRequest request) {
        return deliveries.checkAvailability(slotId, request.postalCode());
    }
}
