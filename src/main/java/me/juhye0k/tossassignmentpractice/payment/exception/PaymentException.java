package me.juhye0k.tossassignmentpractice.payment.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class PaymentException extends RuntimeException {

    private final HttpStatus status;
    private final String errorCode;
    private final String message;

    public PaymentException(ExceptionType exceptionType) {
        this.status = exceptionType.getHttpStatus();
        this.errorCode = exceptionType.getErrorCode();
        this.message = exceptionType.getMessage();
    }

//    public static PaymentException invalidStatus(String message) {
//        return new PaymentException(HttpStatus.BAD_REQUEST, "INVALID_PAYMENT_STATUS", message);
//    }
//
//    public static PaymentException notFound(String paymentKey) {
//        return new PaymentException(HttpStatus.NOT_FOUND, "PAYMENT_NOT_FOUND",
//                "결제를 찾을 수 없습니다: " + paymentKey);
//    }
//
//    public static PaymentException duplicateOrder(String orderId) {
//        return new PaymentException(HttpStatus.CONFLICT, "DUPLICATE_ORDER",
//                "이미 존재하는 주문입니다: " + orderId);
//    }
//
//    public static PaymentException invalidCancelAmount(String message) {
//        return new PaymentException(HttpStatus.BAD_REQUEST, "INVALID_CANCEL_AMOUNT", message);
//    }
}
