package me.juhye0k.tossassignmentpractice.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@NoArgsConstructor
public class PaymentApproveRequest {

    /** 가맹점 주문 ID */
    @NotBlank
    private String orderId;

    /** 가맹점 ID */
    @NotBlank
    private String merchantId;

    /** 결제 수단 (CARD, BANK_TRANSFER, VIRTUAL_ACCOUNT) */
    @NotBlank
    private String payMethod;

    /** 결제 금액 */
    @NotNull
    @Positive
    private BigDecimal amount;

    /**
     * 멱등키.
     * 동일한 idempotencyKey로 요청하면 기존 결과를 반환해야 합니다.
     */
    @NotBlank
    private String idempotencyKey;
}
