package be.maaltijdboxen.orderservice.client;

import be.maaltijdboxen.orderservice.security.UserContext;
import be.maaltijdboxen.orderservice.security.UserContextHolder;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Component
public class FeignUserContextInterceptor implements RequestInterceptor {

    @Override
    public void apply(RequestTemplate template) {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return;
        }
        Object value = attributes.getRequest().getAttribute(UserContextHolder.ATTRIBUTE);
        if (value instanceof UserContext context) {
            template.header("X-USER", context.userId().toString());
            template.header("X-ROLE", context.role().name());
        }
    }
}
