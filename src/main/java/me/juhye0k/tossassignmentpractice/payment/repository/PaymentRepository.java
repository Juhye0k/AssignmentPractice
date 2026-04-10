package me.juhye0k.tossassignmentpractice.payment.repository;

import me.juhye0k.tossassignmentpractice.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByPaymentKey(String paymentKey);

    Optional<Payment> findByOrderIdAndMerchantId(String orderId, String merchantId);


}
