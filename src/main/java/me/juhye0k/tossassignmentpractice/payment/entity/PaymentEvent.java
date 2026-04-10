package me.juhye0k.tossassignmentpractice.payment.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 결제 이벤트 (INSERT-ONLY 원장)
 *
 * 결제 승인, 취소 등 모든 이력을 INSERT로만 기록합니다.
 * 한 번 저장된 레코드는 절대 UPDATE하지 않습니다.
 *
 * 이 테이블을 통해:
 * - 결제의 전체 히스토리를 추적할 수 있습니다.
 * - 정산 시스템이 이 데이터를 기반으로 정산 금액을 계산합니다.
 */
@Entity
@Table(name = "payment_event",
        indexes = @Index(name = "idx_payment_event_payment_id", columnList = "paymentId"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PaymentEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 결제 ID (Payment.id)  한 결제에 대해 승인/취소 이벤트가 여러 개 생길 수 있으므로 어떤 이벤트인지 */
    @Column(nullable = false)
    private Long paymentId;

    /** 결제 고유 키 -> 외부 결제 시스템이나 비즈니스에서 쓰는 결제 고유 키 */
    @Column(nullable = false, length = 64)
    private String paymentKey;

    /** 이벤트 유형 (승인/취소) */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentEventType eventType;

    /** 이벤트 금액 (승인금액 또는 취소금액) */
    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal amount;

    /** 멱등키 - 동일한 요청의 중복 처리를 방지합니다 db에서 중복 저장을 막음. 같은 취소 요청을 두 번 보내도 같은 키면 한 번만 인정하도록 설계*/
    @Column(nullable = false, unique = true, length = 64)
    private String idempotencyKey;

    /** 가맹점 ID */
    @Column(nullable = false, length = 32)
    private String merchantId;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public static PaymentEvent createApproval(Long paymentId, String paymentKey,
                                               BigDecimal amount, String idempotencyKey,
                                               String merchantId) {
        PaymentEvent event = new PaymentEvent();
        event.paymentId = paymentId;
        event.paymentKey = paymentKey;
        event.eventType = PaymentEventType.APPROVAL;
        event.amount = amount;
        event.idempotencyKey = idempotencyKey;
        event.merchantId = merchantId;
        event.createdAt = LocalDateTime.now();
        return event;
    }

    public static PaymentEvent createCancel(Long paymentId, String paymentKey,
                                             BigDecimal amount, String idempotencyKey,
                                             String merchantId) {
        PaymentEvent event = new PaymentEvent();
        event.paymentId = paymentId;
        event.paymentKey = paymentKey;
        event.eventType = PaymentEventType.CANCEL;
        event.amount = amount;
        event.idempotencyKey = idempotencyKey;
        event.merchantId = merchantId;
        event.createdAt = LocalDateTime.now();
        return event;
    }
}
