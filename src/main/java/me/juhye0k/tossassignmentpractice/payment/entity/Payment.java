package me.juhye0k.tossassignmentpractice.payment.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import me.juhye0k.tossassignmentpractice.payment.exception.ExceptionType;
import me.juhye0k.tossassignmentpractice.payment.exception.PaymentException;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 결제 (Payment)
 *
 * 하나의 결제 요청을 나타냅니다.
 * 결제의 현재 상태와 잔액을 관리합니다.
 */
@Entity
@Table(name = "payment")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 외부에 노출되는 결제 고유 키 (예: "pay_abc123") */
    @Column(nullable = false, unique = true, length = 64)
    private String paymentKey;

    /** 가맹점 주문 ID */
    @Column(nullable = false, length = 64)
    private String orderId;

    /** 가맹점 ID */
    @Column(nullable = false, length = 32)
    private String merchantId;

    /** 결제 수단 */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PayMethod payMethod;

    /** 총 결제 금액 (최초 승인 금액) */
    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal totalAmount;

    /** 취소 가능 잔액 (승인 금액 - 누적 취소 금액) */
    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal balanceAmount;

    /** 결제 상태 */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status;



    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    /** 낙관적 락을 위한 버전 */
    @Version
    private Long version;

    public static Payment create(String paymentKey, String orderId, String merchantId,
                                  PayMethod payMethod, BigDecimal amount) {
        Payment payment = new Payment();
        payment.paymentKey = paymentKey;
        payment.orderId = orderId;
        payment.merchantId = merchantId;
        payment.payMethod = payMethod;
        payment.totalAmount = amount;
        payment.balanceAmount = amount;
        payment.status = PaymentStatus.READY;
        payment.createdAt = LocalDateTime.now();
        payment.updatedAt = LocalDateTime.now();
        return payment;
    }

    // TODO (1-1): 결제 승인 처리 메서드를 구현하세요.
    //  - status를 APPROVED로 변경합니다.
    //  - READY 상태가 아니면 예외를 발생시켜야 합니다.
    public void approve() {
        if(status != PaymentStatus.READY)
            throw new PaymentException(ExceptionType.INVALID_PAYMENT_STATUS);
        status = PaymentStatus.APPROVED;
        updatedAt = LocalDateTime.now();
    }

    // TODO (1-2): 결제 취소 처리 메서드를 구현하세요.
    //  - cancelAmount만큼 balanceAmount를 차감합니다.
    //  - balanceAmount가 0이 되면 CANCELED, 0보다 크면 PARTIAL_CANCELED로 변경합니다.
    //  - APPROVED 또는 PARTIAL_CANCELED 상태가 아니면 예외를 발생시켜야 합니다.
    //  - cancelAmount가 balanceAmount보다 크면 예외를 발생시켜야 합니다.
    //  - cancelAmount가 0 이하이면 예외를 발생시켜야 합니다.
    public void cancel(BigDecimal cancelAmount) {
        if(status != PaymentStatus.APPROVED && status != PaymentStatus.PARTIAL_CANCELED)
                throw new PaymentException(ExceptionType.INVALID_PAYMENT_STATUS);
        if(cancelAmount == null || cancelAmount.compareTo(BigDecimal.ZERO) <= 0)
            throw new PaymentException(ExceptionType.INVALID_VALUE);
        if(balanceAmount.compareTo(cancelAmount)<0)
            throw new PaymentException(ExceptionType.INVALID_VALUE);
        balanceAmount = balanceAmount.subtract(cancelAmount);


        status = balanceAmount.compareTo(BigDecimal.ZERO) == 0 ? PaymentStatus.CANCELED : PaymentStatus.PARTIAL_CANCELED;
        updatedAt = LocalDateTime.now();
    }
}
