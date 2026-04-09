package me.juhye0k.tossassignmentpractice.settlement.dto;

import lombok.Builder;
import lombok.Getter;
import me.juhye0k.tossassignmentpractice.settlement.entity.Settlement;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Builder
public class SettlementResponse {

    private Long id;
    private String paymentKey;
    private String merchantId;
    private BigDecimal transactionAmount;
    private BigDecimal feeAmount;
    private BigDecimal vatAmount;
    private BigDecimal settlementAmount;
    private BigDecimal appliedFeeRate;
    private LocalDate settlementDate;
    private String status;

    public static SettlementResponse from(Settlement settlement) {
        return SettlementResponse.builder()
                .id(settlement.getId())
                .paymentKey(settlement.getPaymentKey())
                .merchantId(settlement.getMerchantId())
                .transactionAmount(settlement.getTransactionAmount())
                .feeAmount(settlement.getFeeAmount())
                .vatAmount(settlement.getVatAmount())
                .settlementAmount(settlement.getSettlementAmount())
                .appliedFeeRate(settlement.getAppliedFeeRate())
                .settlementDate(settlement.getSettlementDate())
                .status(settlement.getStatus().name())
                .build();
    }
}
