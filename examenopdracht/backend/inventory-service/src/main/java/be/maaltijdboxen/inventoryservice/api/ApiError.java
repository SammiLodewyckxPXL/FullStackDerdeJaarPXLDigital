package be.maaltijdboxen.inventoryservice.api;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ApiError(
        String code,
        String message,
        int status,
        String path,
        Instant timestamp,
        String traceId,
        List<Map<String, Object>> details
) {
}
