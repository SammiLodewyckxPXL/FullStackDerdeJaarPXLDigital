package be.maaltijdboxen.recipeservice.security;

import java.util.UUID;

public record UserContext(UUID userId, Role role) {
}
