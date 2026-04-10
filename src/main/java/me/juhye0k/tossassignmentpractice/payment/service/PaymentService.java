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

    // TODO (1-3): 결제 승인 API를 구현하세요.
    //
    // 요구사항:
    //  1) orderId + merchantId 조합이 이미 존재하면 중복 주문 예외를 발생시킵니다.
    //  2) 멱등성을 보장해야 합니다.
    //     - 동일한 idempotencyKey로 요청이 들어오면, 새로 결제를 생성하지 않고
    //       기존 결제 결과를 반환합니다.
    //  3) Payment 엔티티를 생성하고 승인 처리합니다.
    //     - paymentKey는 "pay_" + UUID 형태로 생성합니다.
    //  4) PaymentEvent(APPROVAL)를 INSERT-ONLY 원장에 기록합니다.
    //  5) PaymentResponse를 반환합니다.
    //
    // 힌트:
    //  - PayMethod.valueOf()를 사용하여 문자열을 enum으로 변환할 수 있습니다.
    //  - 동시에 같은 요청이 들어올 경우를 고려하세요.
    @Transactional
    public PaymentResponse approve(PaymentApproveRequest request) {
        Optional<PaymentEvent> existingEvent = paymentEventRepository.findByIdempotencyKey(request.getIdempotencyKey());

        if(existingEvent.isPresent()) {
            Payment payment = paymentRepository.findByPaymentKey(existingEvent.get().getPaymentKey())
                    .orElseThrow(() -> new PaymentException(ExceptionType.INVALID_VALUE));
            return PaymentResponse.from(payment);
        }
        Optional<Payment> duplicatePayment = paymentRepository.findByOrderIdAndMerchantId(request.getOrderId(), request.getMerchantId());
        if(duplicatePayment.isPresent()) {
            throw new PaymentException(ExceptionType.DUPLICATE_ORDER);
        }
        String paymentKey = "pay_" + UUID.randomUUID();
        Payment payment = Payment.create(
                paymentKey,
                request.getOrderId(),
                request.getMerchantId(),
                PayMethod.valueOf(request.getPayMethod()),
                request.getAmount()
        );
        payment.approve();
        Payment savedPayment = paymentRepository.save(payment);
        PaymentEvent paymentEvent = PaymentEvent.createApproval(savedPayment.getId(), paymentKey, request.getAmount(), request.getIdempotencyKey(), request.getMerchantId());
        paymentEventRepository.save(paymentEvent);
        return PaymentResponse.from(savedPayment);
    }

    // TODO (1-4): 결제 취소 API를 구현하세요.
    //
    // 요구사항:
    //  1) paymentKey로 결제를 조회합니다. 없으면 예외를 발생시킵니다.
    //  2) 멱등성을 보장해야 합니다.
    //     - 동일한 idempotencyKey로 요청이 들어오면, 새로 취소를 처리하지 않고
    //       현재 결제 상태를 반환합니다.
    //  3) Payment의 cancel 메서드를 호출하여 잔액을 차감하고 상태를 변경합니다.
    //  4) PaymentEvent(CANCEL)를 INSERT-ONLY 원장에 기록합니다.
    //  5) PaymentResponse를 반환합니다.
    //
    // 힌트:
    //  - 동시에 같은 결제에 대해 취소 요청이 들어올 경우를 고려하세요.
    //  - 낙관적 락(Optimistic Lock)이 실패하면 어떻게 처리해야 할까요?
    @Transactional
    @Retryable(
            value = {OptimisticLockingFailureException.class},
            maxAttempts = 3,
            backoff = @Backoff(delay = 100)
    )
    public PaymentResponse cancel(String paymentKey, PaymentCancelRequest request) {
        Optional<PaymentEvent> existingEvent =
                paymentEventRepository.findByIdempotencyKey(request.getIdempotencyKey());
        if(existingEvent.isPresent()) {
            Payment payment = paymentRepository.findByPaymentKey(existingEvent.get().getPaymentKey())
                    .orElseThrow(() -> new PaymentException(ExceptionType.NOT_FOUND_PAYMENT));
            return PaymentResponse.from(payment);
        }

        Payment existingPayment =
                paymentRepository.findByPaymentKey(existingEvent.get().getPaymentKey())
                        .orElseThrow(()-> new PaymentException(ExceptionType.INVALID_VALUE));
        existingPayment.cancel(request.getCancelAmount());
        PaymentEvent newPaymentEvent = PaymentEvent.createCancel(
                existingPayment.getId(),
                paymentKey,
                request.getCancelAmount(),
                request.getIdempotencyKey(),
                existingPayment.getMerchantId()
        );
        paymentRepository.save(existingPayment);
        paymentEventRepository.save(newPaymentEvent);
        return PaymentResponse.from(existingPayment);
    }
    @Recover
    public PaymentResponse recover(OptimisticLockingFailureException e, String paymentKey, PaymentCancelRequest request) {
        throw new PaymentException(ExceptionType.CONCURRENT_MODIFICATION);
    }
}
