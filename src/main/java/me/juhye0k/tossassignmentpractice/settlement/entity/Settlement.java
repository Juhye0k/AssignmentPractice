package me.juhye0k.tossassignmentpractice.settlement.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 정산 내역
 *
 * 결제 이벤트를 기반으로 가맹점별 정산 금액을 계산한 결과입니다.
 * 각 PaymentEvent에 대해 1:1로 정산 레코드가 생성됩니다.
 */
@Entity
@Table(name = "settlement",
        indexes = {
            @Index(name = "idx_settlement_merchant_date", columnList = "merchantId, settlementDate"),
            @Index(name = "idx_settlement_status", columnList = "status")
        })
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Settlement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 원본 결제 이벤트 ID */
    @Column(nullable = false, unique = true)
    private Long paymentEventId;

    /** 결제 고유 키 */
    @Column(nullable = false, length = 64)
    private String paymentKey;

    /** 가맹점 ID */
    @Column(nullable = false, length = 32)
    private String merchantId;

    /** 거래 금액 (승인 또는 취소 금액) */
    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal transactionAmount;

    /** 수수료 금액 */
    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal feeAmount;

    /** 부가세 금액 */
    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal vatAmount;

    /** 정산 금액 (거래금액 - 수수료 - 부가세) */
    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal settlementAmount;

    /** 적용된 수수료율 (계약 스냅샷) */
    @Column(nullable = false, precision = 5, scale = 4)
    private BigDecimal appliedFeeRate;

    /** 정산 대상 일자 */
    @Column(nullable = false)
    private LocalDate settlementDate;

    /** 정산 상태 */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SettlementStatus status;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public static Settlement create(Long paymentEventId, String paymentKey, String merchantId,
                                     BigDecimal transactionAmount, BigDecimal feeAmount,
                                     BigDecimal vatAmount, BigDecimal settlementAmount,
                                     BigDecimal appliedFeeRate, LocalDate settlementDate) {
        Settlement s = new Settlement();
        s.paymentEventId = paymentEventId;
        s.paymentKey = paymentKey;
        s.merchantId = merchantId;
        s.transactionAmount = transactionAmount;
        s.feeAmount = feeAmount;
        s.vatAmount = vatAmount;
        s.settlementAmount = settlementAmount;
        s.appliedFeeRate = appliedFeeRate;
        s.settlementDate = settlementDate;
        s.status = SettlementStatus.COMPLETED;
        s.createdAt = LocalDateTime.now();
        s.updatedAt = LocalDateTime.now();
        return s;
    }

    public void markFailed() {
        this.status = SettlementStatus.FAILED;
        this.updatedAt = LocalDateTime.now();
    }
}
