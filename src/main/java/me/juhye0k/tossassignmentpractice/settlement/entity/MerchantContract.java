package me.juhye0k.tossassignmentpractice.settlement.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 가맹점 계약 정보
 *
 * 가맹점별 수수료율과 부가세 포함 여부 등 계약 조건을 관리합니다.
 * 정산 시 이 계약 조건에 따라 수수료를 계산합니다.
 */
@Entity
@Table(name = "merchant_contract")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MerchantContract {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 가맹점 ID */
    @Column(nullable = false, unique = true, length = 32)
    private String merchantId;

    /** 가맹점 이름 */
    @Column(nullable = false, length = 100)
    private String merchantName;

    /** 수수료율 (예: 0.035 = 3.5%) */
    @Column(nullable = false, precision = 5, scale = 4)
    private BigDecimal feeRate;

    /** 부가세 포함 여부 (true면 수수료에 VAT 10% 추가) */
    @Column(nullable = false)
    private boolean vatIncluded;
}
