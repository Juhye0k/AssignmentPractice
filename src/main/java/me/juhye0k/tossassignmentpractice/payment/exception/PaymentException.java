package me.juhye0k.tossassignmentpractice.payment.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class PaymentException extends RuntimeException {

    private final HttpStatus status;
    private final String errorCode;

    public PaymentException(ExceptionType exceptionType) {
        super(exceptionType.getMessage());
        this.status = exceptionType.getHttpStatus();
        this.errorCode = exceptionType.getErrorCode();
    }
}
