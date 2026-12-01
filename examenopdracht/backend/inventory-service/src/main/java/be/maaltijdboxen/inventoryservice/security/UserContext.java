package be.maaltijdboxen.inventoryservice.security;

import java.util.UUID;

public record UserContext(UUID userId, Role role) {
}
