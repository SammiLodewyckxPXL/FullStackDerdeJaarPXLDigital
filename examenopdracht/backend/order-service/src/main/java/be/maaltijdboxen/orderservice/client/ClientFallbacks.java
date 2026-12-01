package be.maaltijdboxen.orderservice.client;

import be.maaltijdboxen.orderservice.api.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

public final class ClientFallbacks {

    private static final Logger log = LoggerFactory.getLogger(ClientFallbacks.class);

    private ClientFallbacks() {
    }

    private static RuntimeException rethrowOrUnavailable(String serviceName, Throwable cause) {
        if (cause instanceof ApiException apiException) {
            return apiException;
        }
        log.warn("Synchrone aanroep naar {} mislukt: {}", serviceName, cause.getMessage());
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "DEPENDENCY_UNAVAILABLE",
                "Een vereiste service (" + serviceName + ") is momenteel niet beschikbaar.");
    }

    @Component
    public static class RecipeFallbackFactory implements FallbackFactory<RecipeClient> {
        @Override
        public RecipeClient create(Throwable cause) {
            return id -> {
                throw rethrowOrUnavailable("recipe-service", cause);
            };
        }
    }

    @Component
    public static class InventoryFallbackFactory implements FallbackFactory<InventoryClient> {
        @Override
        public InventoryClient create(Throwable cause) {
            return request -> {
                throw rethrowOrUnavailable("inventory-service", cause);
            };
        }
    }

    @Component
    public static class DeliveryFallbackFactory implements FallbackFactory<DeliveryClient> {
        @Override
        public DeliveryClient create(Throwable cause) {
            return (slotId, request) -> {
                throw rethrowOrUnavailable("delivery-service", cause);
            };
        }
    }
}
