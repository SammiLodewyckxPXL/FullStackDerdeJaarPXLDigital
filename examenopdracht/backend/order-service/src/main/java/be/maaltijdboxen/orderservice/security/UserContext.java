package be.maaltijdboxen.orderservice.security;

import java.util.UUID;

public record UserContext(UUID userId, Role role) {
}
