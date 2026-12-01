package be.maaltijdboxen.inventoryservice.security;

import be.maaltijdboxen.inventoryservice.api.ApiError;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class UserContextFilter extends OncePerRequestFilter {

    private final JsonMapper jsonMapper;

    public UserContextFilter(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI();
        return path == null || !path.startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String user = request.getHeader("X-USER");
        String roleHeader = request.getHeader("X-ROLE");
        if (user == null || user.isBlank() || roleHeader == null || roleHeader.isBlank()) {
            write(response, request, 401, "USER_CONTEXT_REQUIRED", "X-USER en X-ROLE zijn verplicht.");
            return;
        }
        UUID userId;
        try {
            userId = UUID.fromString(user.trim());
        } catch (IllegalArgumentException ex) {
            write(response, request, 400, "INVALID_USER_CONTEXT", "X-USER moet een UUID zijn.");
            return;
        }
        Role role;
        try {
            role = Role.valueOf(roleHeader.trim());
        } catch (IllegalArgumentException ex) {
            write(response, request, 400, "INVALID_USER_CONTEXT", "X-ROLE moet KLANT, MEDEWERKER of CHAUFFEUR zijn.");
            return;
        }
        request.setAttribute(UserContextHolder.ATTRIBUTE, new UserContext(userId, role));
        filterChain.doFilter(request, response);
    }

    private void write(HttpServletResponse response, HttpServletRequest request, int status, String code, String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(jsonMapper.writeValueAsString(new ApiError(
                code, message, status, request.getRequestURI(), Instant.now(), null, List.of())));
    }
}
