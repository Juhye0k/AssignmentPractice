package me.juhye0k.tossassignmentpractice.payment.repository;

import me.juhye0k.tossassignmentpractice.payment.entity.Payment;
import me.juhye0k.tossassignmentpractice.payment.entity.PaymentEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentEventRepository extends JpaRepository<PaymentEvent, Long> {

    Optional<PaymentEvent> findByIdempotencyKey(String idempotencyKey);

    List<PaymentEvent> findByPaymentIdOrderByCreatedAtAsc(Long paymentId);

    boolean existsByIdempotencyKey(String idempotencyKey);

    Optional<PaymentEvent> findByOrderIdAndMerchantId(String orderId, String merchantId);

    Optional<PaymentEvent> findByPaymentKey(String paymentId);
}
