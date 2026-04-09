package me.juhye0k.tossassignmentpractice.payment.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import me.juhye0k.tossassignmentpractice.payment.dto.PaymentApproveRequest;
import me.juhye0k.tossassignmentpractice.payment.dto.PaymentCancelRequest;
import me.juhye0k.tossassignmentpractice.payment.dto.PaymentResponse;
import me.juhye0k.tossassignmentpractice.payment.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    /** 결제 단건 조회 */
    @GetMapping("/{paymentKey}")
    public ResponseEntity<PaymentResponse> getPayment(@PathVariable String paymentKey) {
        return ResponseEntity.ok(paymentService.getPayment(paymentKey));
    }

    /** 결제 승인 */
    @PostMapping("/approve")
    public ResponseEntity<PaymentResponse> approve(@Valid @RequestBody PaymentApproveRequest request) {
        return ResponseEntity.ok(paymentService.approve(request));
    }

    /** 결제 취소 */
    @PostMapping("/{paymentKey}/cancel")
    public ResponseEntity<PaymentResponse> cancel(
            @PathVariable String paymentKey,
            @Valid @RequestBody PaymentCancelRequest request) {
        return ResponseEntity.ok(paymentService.cancel(paymentKey, request));
    }
}
