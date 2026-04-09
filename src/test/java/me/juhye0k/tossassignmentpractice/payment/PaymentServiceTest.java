package me.juhye0k.tossassignmentpractice.payment;

import me.juhye0k.tossassignmentpractice.payment.dto.PaymentApproveRequest;
import me.juhye0k.tossassignmentpractice.payment.dto.PaymentCancelRequest;
import me.juhye0k.tossassignmentpractice.payment.dto.PaymentResponse;
import me.juhye0k.tossassignmentpractice.payment.exception.PaymentException;
import me.juhye0k.tossassignmentpractice.payment.repository.PaymentEventRepository;
import me.juhye0k.tossassignmentpractice.payment.service.PaymentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class PaymentServiceTest {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private PaymentEventRepository paymentEventRepository;

    private PaymentApproveRequest createApproveRequest(String orderId, String merchantId,
                                                        String payMethod, long amount,
                                                        String idempotencyKey) {
        PaymentApproveRequest request = new PaymentApproveRequest();
        setField(request, "orderId", orderId);
        setField(request, "merchantId", merchantId);
        setField(request, "payMethod", payMethod);
        setField(request, "amount", BigDecimal.valueOf(amount));
        setField(request, "idempotencyKey", idempotencyKey);
        return request;
    }

    private PaymentCancelRequest createCancelRequest(String reason, long cancelAmount,
                                                      String idempotencyKey) {
        PaymentCancelRequest request = new PaymentCancelRequest();
        setField(request, "cancelReason", reason);
        setField(request, "cancelAmount", BigDecimal.valueOf(cancelAmount));
        setField(request, "idempotencyKey", idempotencyKey);
        return request;
    }

    private void setField(Object obj, String fieldName, Object value) {
        try {
            Field field = obj.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(obj, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    @DisplayName("정상 결제 승인")
    void approvePayment() {
        PaymentApproveRequest request = createApproveRequest(
                "order_001", "merchant_001", "CARD", 50000, "idk_001");

        PaymentResponse response = paymentService.approve(request);

        assertThat(response.getPaymentKey()).startsWith("pay_");
        assertThat(response.getStatus()).isEqualTo("APPROVED");
        assertThat(response.getTotalAmount()).isEqualByComparingTo(BigDecimal.valueOf(50000));
        assertThat(response.getBalanceAmount()).isEqualByComparingTo(BigDecimal.valueOf(50000));
    }

    @Test
    @DisplayName("멱등성 - 동일 idempotencyKey로 재요청 시 같은 결과 반환")
    void idempotentApproval() {
        PaymentApproveRequest request = createApproveRequest(
                "order_002", "merchant_001", "CARD", 30000, "idk_002");

        PaymentResponse first = paymentService.approve(request);
        PaymentResponse second = paymentService.approve(request);

        assertThat(first.getPaymentKey()).isEqualTo(second.getPaymentKey());
        assertThat(paymentEventRepository.findAll()).hasSize(1);
    }

    @Test
    @DisplayName("중복 주문 방지 - 같은 orderId + merchantId")
    void duplicateOrderPrevention() {
        PaymentApproveRequest first = createApproveRequest(
                "order_003", "merchant_001", "CARD", 50000, "idk_003");
        PaymentApproveRequest second = createApproveRequest(
                "order_003", "merchant_001", "CARD", 30000, "idk_004");

        paymentService.approve(first);

        assertThatThrownBy(() -> paymentService.approve(second))
                .isInstanceOf(PaymentException.class);
    }

    @Test
    @DisplayName("전체 취소")
    void fullCancel() {
        PaymentApproveRequest approveReq = createApproveRequest(
                "order_004", "merchant_001", "CARD", 50000, "idk_005");
        PaymentResponse approved = paymentService.approve(approveReq);

        PaymentCancelRequest cancelReq = createCancelRequest(
                "고객 변심", 50000, "idk_cancel_005");
        PaymentResponse canceled = paymentService.cancel(approved.getPaymentKey(), cancelReq);

        assertThat(canceled.getStatus()).isEqualTo("CANCELED");
        assertThat(canceled.getBalanceAmount()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("부분 취소")
    void partialCancel() {
        PaymentApproveRequest approveReq = createApproveRequest(
                "order_005", "merchant_001", "CARD", 50000, "idk_006");
        PaymentResponse approved = paymentService.approve(approveReq);

        PaymentCancelRequest cancelReq = createCancelRequest(
                "일부 반품", 20000, "idk_cancel_006");
        PaymentResponse partialCanceled = paymentService.cancel(approved.getPaymentKey(), cancelReq);

        assertThat(partialCanceled.getStatus()).isEqualTo("PARTIAL_CANCELED");
        assertThat(partialCanceled.getBalanceAmount()).isEqualByComparingTo(BigDecimal.valueOf(30000));
    }

    @Test
    @DisplayName("부분 취소 후 나머지 전체 취소")
    void partialThenFullCancel() {
        PaymentApproveRequest approveReq = createApproveRequest(
                "order_006", "merchant_001", "CARD", 50000, "idk_007");
        PaymentResponse approved = paymentService.approve(approveReq);
        String paymentKey = approved.getPaymentKey();

        paymentService.cancel(paymentKey, createCancelRequest("부분", 20000, "idk_cancel_007a"));
        PaymentResponse result = paymentService.cancel(paymentKey,
                createCancelRequest("나머지", 30000, "idk_cancel_007b"));

        assertThat(result.getStatus()).isEqualTo("CANCELED");
        assertThat(result.getBalanceAmount()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("초과 취소 방지")
    void overCancelPrevention() {
        PaymentApproveRequest approveReq = createApproveRequest(
                "order_007", "merchant_001", "CARD", 50000, "idk_008");
        PaymentResponse approved = paymentService.approve(approveReq);

        PaymentCancelRequest cancelReq = createCancelRequest(
                "초과", 60000, "idk_cancel_008");

        assertThatThrownBy(() -> paymentService.cancel(approved.getPaymentKey(), cancelReq))
                .isInstanceOf(PaymentException.class);
    }

    @Test
    @DisplayName("취소 멱등성 - 동일 idempotencyKey로 재요청")
    void idempotentCancel() {
        PaymentApproveRequest approveReq = createApproveRequest(
                "order_008", "merchant_001", "CARD", 50000, "idk_009");
        PaymentResponse approved = paymentService.approve(approveReq);

        PaymentCancelRequest cancelReq = createCancelRequest(
                "취소", 20000, "idk_cancel_009");

        PaymentResponse first = paymentService.cancel(approved.getPaymentKey(), cancelReq);
        PaymentResponse second = paymentService.cancel(approved.getPaymentKey(), cancelReq);

        assertThat(first.getBalanceAmount()).isEqualByComparingTo(second.getBalanceAmount());
        long cancelEventCount = paymentEventRepository.findAll().stream()
                .filter(e -> e.getEventType().name().equals("CANCEL"))
                .count();
        assertThat(cancelEventCount).isEqualTo(1);
    }

    @Test
    @DisplayName("동시 취소 요청 - 데이터 정합성 보장")
    void concurrentCancelSafety() throws Exception {
        PaymentApproveRequest approveReq = createApproveRequest(
                "order_009", "merchant_001", "CARD", 50000, "idk_010");
        PaymentResponse approved = paymentService.approve(approveReq);
        String paymentKey = approved.getPaymentKey();

        int threadCount = 5;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        List<Future<PaymentResponse>> futures = new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {
            final int idx = i;
            futures.add(executor.submit(() -> {
                latch.countDown();
                latch.await();
                PaymentCancelRequest cancelReq = createCancelRequest(
                        "동시취소", 20000, "idk_concurrent_cancel_" + idx);
                return paymentService.cancel(paymentKey, cancelReq);
            }));
        }

        int successCount = 0;
        int failCount = 0;
        for (Future<PaymentResponse> future : futures) {
            try {
                future.get(10, TimeUnit.SECONDS);
                successCount++;
            } catch (ExecutionException e) {
                failCount++;
            }
        }
        executor.shutdown();

        // 50,000원에서 20,000원씩 취소하면 최대 2건만 성공해야 함
        assertThat(successCount).isLessThanOrEqualTo(2);

        PaymentResponse finalState = paymentService.getPayment(paymentKey);
        assertThat(finalState.getBalanceAmount()).isGreaterThanOrEqualTo(BigDecimal.ZERO);
    }
}
