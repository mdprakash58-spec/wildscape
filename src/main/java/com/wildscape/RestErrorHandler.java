package com.wildscape;

import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestControllerAdvice
public class RestErrorHandler {
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<?> status(ResponseStatusException exception) {
        HttpStatusCode code = exception.getStatusCode();
        return ResponseEntity.status(code).body(Map.of("status", "error", "message",
            exception.getReason() == null ? "Request could not be completed." : exception.getReason()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<?> invalid(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream().findFirst()
            .map(error -> error.getDefaultMessage() == null ? "Invalid form data." : error.getDefaultMessage())
            .orElse("Invalid form data.");
        return ResponseEntity.badRequest().body(Map.of("status", "error", "message", message));
    }
}
