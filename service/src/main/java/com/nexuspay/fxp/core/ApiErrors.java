package com.nexuspay.fxp.core;

import java.util.Map;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Turns {@link ApiException} into {@code {statusCode, reasonCode, name, description}}, as NexusPay answers. */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = {"com.nexuspay.fxp.callback", "com.nexuspay.fxp.pricing.publish"})
public class ApiErrors {

    public static Map<String, String> body(String reasonCode, String name, String description) {
        return Map.of("statusCode", "RJCT", "reasonCode", reasonCode, "name", name, "description", description);
    }

    @ExceptionHandler(ApiException.class)
    ResponseEntity<Map<String, String>> api(ApiException e) {
        return ResponseEntity.status(e.status()).body(body(e.reasonCode(), e.name(), e.getMessage()));
    }
}
