package me.juhye0k.tossassignmentpractice.payment.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ExceptionType {

    INVALID_PAYMENT_STATUS(HttpStatus.CONFLICT,"P001","유효하지 않은 결제 상태입니다."),
    DUPLICATE_ORDER(HttpStatus.CONFLICT, "P002", "이미 처리된 주문입니다."),
    IDEMPOTENCY_KEY_CONFLICT(HttpStatus.CONFLICT,"P003","동일한 idempotency key로 다른 요청이 들어왔습니다."),
    INVALID_VALUE(HttpStatus.CONFLICT,"P004","유효값을 벗어났습니다."),
    NOT_FOUND_PAYMENT(HttpStatus.NOT_FOUND, "P005","결제를 찾을 수 없습니다."),

    CONCURRENT_MODIFICATION(HttpStatus.CONFLICT,"C001","동시성 충돌.");
    ExceptionType(HttpStatus httpStatus, String p001, String s) {
        this.httpStatus = httpStatus;
        this.errorCode = p001;
        this.message = s;
    }

    private final HttpStatus httpStatus;
    private final String errorCode;
    private final String message;
}
