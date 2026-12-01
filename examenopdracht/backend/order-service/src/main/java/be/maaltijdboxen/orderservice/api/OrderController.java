package be.maaltijdboxen.orderservice.api;

import be.maaltijdboxen.orderservice.api.OrderDtos.OrderCreate;
import be.maaltijdboxen.orderservice.api.OrderDtos.OrderResponse;
import be.maaltijdboxen.orderservice.security.RequireRole;
import be.maaltijdboxen.orderservice.security.Role;
import be.maaltijdboxen.orderservice.security.UserContextHolder;
import be.maaltijdboxen.orderservice.service.OrderApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderApplicationService orders;

    public OrderController(OrderApplicationService orders) {
        this.orders = orders;
    }

    @GetMapping
    @RequireRole(Role.KLANT)
    public List<OrderResponse> list() {
        UserContextHolder.require(Role.KLANT);
        return orders.list(UserContextHolder.get().userId());
    }

    @GetMapping("/{id}")
    @RequireRole(Role.KLANT)
    public OrderResponse detail(@PathVariable UUID id) {
        UserContextHolder.require(Role.KLANT);
        return orders.detail(id, UserContextHolder.get().userId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequireRole(Role.KLANT)
    public OrderResponse create(@Valid @RequestBody OrderCreate request) {
        UserContextHolder.require(Role.KLANT);
        return orders.create(UserContextHolder.get().userId(), request);
    }

    @PatchMapping("/{id}/cancel")
    @RequireRole(Role.KLANT)
    public OrderResponse cancel(@PathVariable UUID id) {
        UserContextHolder.require(Role.KLANT);
        return orders.cancel(id, UserContextHolder.get().userId());
    }
}
