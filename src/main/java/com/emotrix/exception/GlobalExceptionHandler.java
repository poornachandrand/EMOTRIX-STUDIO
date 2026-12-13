package com.emotrix.exception;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, String>> bad(IllegalArgumentException e) { return body(HttpStatus.BAD_REQUEST, e.getMessage()); }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, String>> invalid(MethodArgumentNotValidException e) {
        String m = e.getBindingResult().getFieldErrors().stream().findFirst()
                .map(f -> f.getField() + ": " + f.getDefaultMessage()).orElse("Invalid request");
        return body(HttpStatus.BAD_REQUEST, m);
    }
    @ExceptionHandler(NotFoundException.class)
    ResponseEntity<Map<String, String>> nf(NotFoundException e) { return body(HttpStatus.NOT_FOUND, e.getMessage()); }
    @ExceptionHandler(ConflictException.class)
    ResponseEntity<Map<String, String>> conflict(ConflictException e) { return body(HttpStatus.CONFLICT, e.getMessage()); }
    @ExceptionHandler({ConsentRequiredException.class, AccessDeniedException.class})
    ResponseEntity<Map<String, String>> denied(RuntimeException e) { return body(HttpStatus.FORBIDDEN, e.getMessage()); }
    private static ResponseEntity<Map<String, String>> body(HttpStatus s, String m) {
        return ResponseEntity.status(s).body(Map.of("error", m == null ? s.getReasonPhrase() : m));
    }
}
