package me.juhye0k.tossassignmentpractice.payment.repository;

import me.juhye0k.tossassignmentpractice.payment.entity.PaymentEvent;
import me.juhye0k.tossassignmentpractice.payment.entity.PaymentEventType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentEventRepository extends JpaRepository<PaymentEvent, Long> {

    Optional<PaymentEvent> findByIdempotencyKey(String idempotencyKey);

    Optional<PaymentEvent> findByIdempotencyKeyAndEventType(String idempotencyKey, PaymentEventType eventType);

    List<PaymentEvent> findByPaymentIdOrderByCreatedAtAsc(Long paymentId);

    boolean existsByIdempotencyKey(String idempotencyKey);
}
