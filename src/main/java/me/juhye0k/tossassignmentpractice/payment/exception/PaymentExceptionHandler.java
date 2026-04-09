package me.juhye0k.tossassignmentpractice.payment.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class PaymentExceptionHandler {

    @ExceptionHandler(PaymentException.class)
    public ResponseEntity<Map<String, String>> handlePaymentException(PaymentException e) {
        return ResponseEntity.status(e.getStatus())
                .body(Map.of(
                        "code", e.getErrorCode(),
                        "message", e.getMessage()
                ));
    }
}
