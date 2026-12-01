package be.maaltijdboxen.deliveryservice.security;

import java.util.UUID;

public record UserContext(UUID userId, Role role) {
}
