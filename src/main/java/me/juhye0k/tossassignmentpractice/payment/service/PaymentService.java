package me.juhye0k.tossassignmentpractice.payment.service;

import lombok.RequiredArgsConstructor;
import me.juhye0k.tossassignmentpractice.payment.dto.PaymentApproveRequest;
import me.juhye0k.tossassignmentpractice.payment.dto.PaymentCancelRequest;
import me.juhye0k.tossassignmentpractice.payment.dto.PaymentResponse;
import me.juhye0k.tossassignmentpractice.payment.entity.*;
import me.juhye0k.tossassignmentpractice.payment.exception.ExceptionType;
import me.juhye0k.tossassignmentpractice.payment.exception.PaymentException;
import me.juhye0k.tossassignmentpractice.payment.repository.PaymentEventRepository;
import me.juhye0k.tossassignmentpractice.payment.repository.PaymentRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentEventRepository paymentEventRepository;

    /**
     * 결제 단건 조회
     */
    @Transactional(readOnly = true)
    public PaymentResponse getPayment(String paymentKey) {
        Payment payment = paymentRepository.findByPaymentKey(paymentKey)
                .orElseThrow(() -> new PaymentException(ExceptionType.NOT_FOUND_PAYMENT));
        return PaymentResponse.from(payment);
    }

    /**
     * 결제 승인.
     *
     * 멱등성: 동일한 idempotencyKey(APPROVAL)로 재요청 시 기존 결제를 그대로 반환.
     * 동시성: 같은 idempotencyKey 또는 같은 orderId+merchantId가 거의 동시에 들어와도
     *        unique 제약 + DataIntegrityViolationException 핸들링으로 단 한 건만 성공.
     */
    @Transactional
    public PaymentResponse approve(PaymentApproveRequest request) {
        Optional<PaymentEvent> existingEvent = paymentEventRepository
                .findByIdempotencyKeyAndEventType(request.getIdempotencyKey(), PaymentEventType.APPROVAL);
        if (existingEvent.isPresent()) {
            Payment payment = paymentRepository.findByPaymentKey(existingEvent.get().getPaymentKey())
                    .orElseThrow(() -> new PaymentException(ExceptionType.NOT_FOUND_PAYMENT));
            return PaymentResponse.from(payment);
        }

        paymentRepository.findByOrderIdAndMerchantId(request.getOrderId(), request.getMerchantId())
                .ifPresent(p -> { throw new PaymentException(ExceptionType.DUPLICATE_ORDER); });

        String paymentKey = "pay_" + UUID.randomUUID();
        Payment payment = Payment.create(
                paymentKey,
                request.getOrderId(),
                request.getMerchantId(),
                PayMethod.valueOf(request.getPayMethod()),
                request.getAmount()
        );
        payment.approve();

        try {
            Payment savedPayment = paymentRepository.save(payment);
            PaymentEvent paymentEvent = PaymentEvent.createApproval(
                    savedPayment.getId(),
                    paymentKey,
                    request.getAmount(),
                    request.getIdempotencyKey(),
                    request.getMerchantId()
            );
            paymentEventRepository.save(paymentEvent);
            return PaymentResponse.from(savedPayment);
        } catch (DataIntegrityViolationException e) {
            // 동시 요청 경합: 다른 트랜잭션이 같은 idempotencyKey로 먼저 커밋한 경우 기존 결제를 반환.
            return paymentEventRepository
                    .findByIdempotencyKeyAndEventType(request.getIdempotencyKey(), PaymentEventType.APPROVAL)
                    .flatMap(ev -> paymentRepository.findByPaymentKey(ev.getPaymentKey()))
                    .map(PaymentResponse::from)
                    .orElseThrow(() -> new PaymentException(ExceptionType.DUPLICATE_ORDER));
        }
    }

    /**
     * 결제 취소.
     *
     * 멱등성: 동일한 idempotencyKey(CANCEL)로 재요청 시 현재 결제 상태 반환.
     * 동시성:
     *  - 낙관적 락(@Version) 실패 시 @Retryable 로 재시도.
     *  - 모두 실패하면 @Recover 에서 CONCURRENT_MODIFICATION 예외.
     *  - 동일 idempotencyKey 경합은 DataIntegrityViolationException 로 처리.
     */
    @Transactional
    @Retryable(
            value = {OptimisticLockingFailureException.class},
            maxAttempts = 3,
            backoff = @Backoff(delay = 100)
    )
    public PaymentResponse cancel(String paymentKey, PaymentCancelRequest request) {
        Optional<PaymentEvent> existingEvent = paymentEventRepository
                .findByIdempotencyKeyAndEventType(request.getIdempotencyKey(), PaymentEventType.CANCEL);
        if (existingEvent.isPresent()) {
            Payment payment = paymentRepository.findByPaymentKey(existingEvent.get().getPaymentKey())
                    .orElseThrow(() -> new PaymentException(ExceptionType.NOT_FOUND_PAYMENT));
            return PaymentResponse.from(payment);
        }

        Payment payment = paymentRepository.findByPaymentKey(paymentKey)
                .orElseThrow(() -> new PaymentException(ExceptionType.NOT_FOUND_PAYMENT));

        payment.cancel(request.getCancelAmount());

        PaymentEvent cancelEvent = PaymentEvent.createCancel(
                payment.getId(),
                paymentKey,
                request.getCancelAmount(),
                request.getIdempotencyKey(),
                payment.getMerchantId()
        );

        try {
            paymentEventRepository.save(cancelEvent);
            return PaymentResponse.from(payment);
        } catch (DataIntegrityViolationException e) {
            // 동일 idempotencyKey 로 다른 트랜잭션이 먼저 성공한 경우: 최신 상태 조회 후 반환.
            Payment refreshed = paymentRepository.findByPaymentKey(paymentKey)
                    .orElseThrow(() -> new PaymentException(ExceptionType.NOT_FOUND_PAYMENT));
            return PaymentResponse.from(refreshed);
        }
    }

    @Recover
    public PaymentResponse recover(OptimisticLockingFailureException e,
                                   String paymentKey, PaymentCancelRequest request) {
        throw new PaymentException(ExceptionType.CONCURRENT_MODIFICATION);
    }
}
