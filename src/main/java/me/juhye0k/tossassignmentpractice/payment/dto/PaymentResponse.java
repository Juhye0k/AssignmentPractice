package me.juhye0k.tossassignmentpractice.payment.dto;

import lombok.Builder;
import lombok.Getter;
import me.juhye0k.tossassignmentpractice.payment.entity.Payment;

import java.math.BigDecimal;

@Getter
@Builder
public class PaymentResponse {

    private String paymentKey;
    private String orderId;
    private String merchantId;
    private String payMethod;
    private String status;
    private BigDecimal totalAmount;
    private BigDecimal balanceAmount;

    public static PaymentResponse from(Payment payment) {
        return PaymentResponse.builder()
                .paymentKey(payment.getPaymentKey())
                .orderId(payment.getOrderId())
                .merchantId(payment.getMerchantId())
                .payMethod(payment.getPayMethod().name())
                .status(payment.getStatus().name())
                .totalAmount(payment.getTotalAmount())
                .balanceAmount(payment.getBalanceAmount())
                .build();
    }
}
