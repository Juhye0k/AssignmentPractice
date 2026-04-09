package me.juhye0k.tossassignmentpractice.settlement.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 가맹점 정산 요약 (집계 결과)
 */
@Getter
@Builder
public class MerchantSettlementSummary {

    private String merchantId;
    private LocalDate fromDate;
    private LocalDate toDate;

    /** 총 거래 건수 */
    private int totalCount;

    /** 총 거래 금액 */
    private BigDecimal totalTransactionAmount;

    /** 총 수수료 */
    private BigDecimal totalFeeAmount;

    /** 총 부가세 */
    private BigDecimal totalVatAmount;

    /** 총 정산 금액 (가맹점이 실제로 받는 금액) */
    private BigDecimal totalSettlementAmount;

    /** 개별 정산 내역 */
    private List<SettlementResponse> details;
}
