package me.juhye0k.tossassignmentpractice.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@NoArgsConstructor
public class PaymentCancelRequest {

    /** 취소 사유 */
    @NotBlank
    private String cancelReason;

    /** 취소 금액 (부분 취소 지원) */
    @NotNull
    @Positive
    private BigDecimal cancelAmount;

    /**
     * 멱등키.
     * 동일한 idempotencyKey로 요청하면 기존 결과를 반환해야 합니다.
     */
    @NotBlank
    private String idempotencyKey;
}
