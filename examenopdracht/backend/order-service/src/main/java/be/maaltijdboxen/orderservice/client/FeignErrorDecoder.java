package be.maaltijdboxen.orderservice.client;

import be.maaltijdboxen.orderservice.api.ApiError;
import be.maaltijdboxen.orderservice.api.ApiException;
import feign.Response;
import feign.codec.ErrorDecoder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;

@Component
public class FeignErrorDecoder implements ErrorDecoder {

    private final ErrorDecoder defaultDecoder = new Default();
    private final JsonMapper jsonMapper;

    public FeignErrorDecoder(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public Exception decode(String methodKey, Response response) {
        if (response.status() == 404) {
            String message = extractMessage(response, "Opgevraagde resource bestaat niet.");
            return new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", message);
        }
        if (response.status() == 400) {
            String message = extractMessage(response, "De aanvraag is ongeldig.");
            return new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message);
        }
        return defaultDecoder.decode(methodKey, response);
    }

    private String extractMessage(Response response, String fallback) {
        if (response.body() == null) {
            return fallback;
        }
        try (InputStream body = response.body().asInputStream()) {
            ApiError error = jsonMapper.readValue(body, ApiError.class);
            if (error != null && error.message() != null && !error.message().isBlank()) {
                return error.message();
            }
        } catch (IOException | RuntimeException ignored) {
            // Fall back to default message if downstream error body is not ApiError JSON.
        }
        return fallback;
    }
}
