package be.maaltijdboxen.deliveryservice.security;

import be.maaltijdboxen.deliveryservice.api.ApiException;
import jakarta.servlet.RequestDispatcher;
import org.springframework.http.HttpStatus;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

public final class UserContextHolder {

    public static final String ATTRIBUTE = "mealbox.user";

    private UserContextHolder() {
    }

    public static UserContext get() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.currentRequestAttributes();
        Object value = attributes.getRequest().getAttribute(ATTRIBUTE);
        if (value instanceof UserContext context) {
            return context;
        }
        throw new ApiException(HttpStatus.UNAUTHORIZED, "USER_CONTEXT_REQUIRED", "X-USER en X-ROLE zijn verplicht.");
    }

    public static void require(Role... allowed) {
        UserContext context = get();
        for (Role role : allowed) {
            if (context.role() == role) {
                return;
            }
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Deze rol mag deze bewerking niet uitvoeren.");
    }
}
