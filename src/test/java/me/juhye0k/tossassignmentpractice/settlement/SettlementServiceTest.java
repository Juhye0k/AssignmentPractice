package me.juhye0k.tossassignmentpractice.settlement;

import me.juhye0k.tossassignmentpractice.payment.dto.PaymentApproveRequest;
import me.juhye0k.tossassignmentpractice.payment.dto.PaymentResponse;
import me.juhye0k.tossassignmentpractice.payment.service.PaymentService;
import me.juhye0k.tossassignmentpractice.settlement.dto.MerchantSettlementSummary;
import me.juhye0k.tossassignmentpractice.settlement.entity.Settlement;
import me.juhye0k.tossassignmentpractice.settlement.entity.SettlementStatus;
import me.juhye0k.tossassignmentpractice.settlement.repository.SettlementRepository;
import me.juhye0k.tossassignmentpractice.settlement.service.SettlementService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class SettlementServiceTest {

    @Autowired
    private SettlementService settlementService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private SettlementRepository settlementRepository;

    private PaymentApproveRequest createApproveRequest(String orderId, String merchantId,
                                                        long amount, String idempotencyKey) {
        PaymentApproveRequest request = new PaymentApproveRequest();
        setField(request, "orderId", orderId);
        setField(request, "merchantId", merchantId);
        setField(request, "payMethod", "CARD");
        setField(request, "amount", BigDecimal.valueOf(amount));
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
    @DisplayName("기본 정산 처리 - 수수료 계산 정확성")
    void processSettlement_feeCalculation() {
        // merchant_001: 수수료율 3.5%, VAT 포함
        paymentService.approve(createApproveRequest("order_s1", "merchant_001", 50000, "idk_s1"));

        int processed = settlementService.processSettlement();

        assertThat(processed).isEqualTo(1);

        List<Settlement> settlements = settlementRepository.findAll();
        assertThat(settlements).hasSize(1);

        Settlement s = settlements.get(0);
        assertThat(s.getTransactionAmount()).isEqualByComparingTo(BigDecimal.valueOf(50000));
        // 수수료: 50000 * 0.035 = 1750
        assertThat(s.getFeeAmount()).isEqualByComparingTo(BigDecimal.valueOf(1750));
        // 부가세: 1750 * 0.1 = 175
        assertThat(s.getVatAmount()).isEqualByComparingTo(BigDecimal.valueOf(175));
        // 정산금액: 50000 - 1750 - 175 = 48075
        assertThat(s.getSettlementAmount()).isEqualByComparingTo(BigDecimal.valueOf(48075));
        assertThat(s.getAppliedFeeRate()).isEqualByComparingTo(new BigDecimal("0.0350"));
        assertThat(s.getStatus()).isEqualTo(SettlementStatus.COMPLETED);
    }

    @Test
    @DisplayName("VAT 미포함 가맹점 정산")
    void processSettlement_noVat() {
        // merchant_003: 수수료율 3.0%, VAT 미포함
        paymentService.approve(createApproveRequest("order_s2", "merchant_003", 30000, "idk_s2"));

        settlementService.processSettlement();

        Settlement s = settlementRepository.findAll().get(0);
        // 수수료: 30000 * 0.03 = 900
        assertThat(s.getFeeAmount()).isEqualByComparingTo(BigDecimal.valueOf(900));
        // 부가세: 0 (VAT 미포함)
        assertThat(s.getVatAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        // 정산금액: 30000 - 900 = 29100
        assertThat(s.getSettlementAmount()).isEqualByComparingTo(BigDecimal.valueOf(29100));
    }

    @Test
    @DisplayName("소수점 절삭 처리")
    void processSettlement_roundingDown() {
        // merchant_004: 수수료율 4.0%, VAT 포함
        // 15,700 * 0.04 = 628.0
        // 628 * 0.1 = 62.8 → 절삭 → 62
        paymentService.approve(createApproveRequest("order_s3", "merchant_004", 15700, "idk_s3"));

        settlementService.processSettlement();

        Settlement s = settlementRepository.findAll().get(0);
        assertThat(s.getFeeAmount()).isEqualByComparingTo(BigDecimal.valueOf(628));
        assertThat(s.getVatAmount()).isEqualByComparingTo(BigDecimal.valueOf(62));
        assertThat(s.getSettlementAmount()).isEqualByComparingTo(BigDecimal.valueOf(15010));
    }

    @Test
    @DisplayName("중복 정산 방지")
    void processSettlement_noDuplicates() {
        paymentService.approve(createApproveRequest("order_s4", "merchant_001", 50000, "idk_s4"));

        int first = settlementService.processSettlement();
        int second = settlementService.processSettlement();

        assertThat(first).isEqualTo(1);
        assertThat(second).isEqualTo(0);
        assertThat(settlementRepository.findAll()).hasSize(1);
    }

    @Test
    @DisplayName("계약 없는 가맹점은 건너뜀")
    void processSettlement_noContract() {
        paymentService.approve(createApproveRequest("order_s5", "merchant_001", 50000, "idk_s5"));
        paymentService.approve(createApproveRequest("order_s6", "merchant_999", 30000, "idk_s6"));

        int processed = settlementService.processSettlement();

        // merchant_001은 처리, merchant_999는 건너뜀
        assertThat(processed).isGreaterThanOrEqualTo(1);
        List<Settlement> completed = settlementRepository.findAll().stream()
                .filter(s -> s.getStatus() == SettlementStatus.COMPLETED)
                .toList();
        assertThat(completed).hasSize(1);
        assertThat(completed.get(0).getMerchantId()).isEqualTo("merchant_001");
    }

    @Test
    @DisplayName("가맹점별 정산 요약 조회")
    void getMerchantSummary() {
        paymentService.approve(createApproveRequest("order_s7", "merchant_001", 50000, "idk_s7"));
        paymentService.approve(createApproveRequest("order_s8", "merchant_001", 30000, "idk_s8"));
        paymentService.approve(createApproveRequest("order_s9", "merchant_002", 20000, "idk_s9"));

        settlementService.processSettlement();

        LocalDate today = LocalDate.now();
        MerchantSettlementSummary summary = settlementService.getMerchantSummary(
                "merchant_001", today.minusDays(1), today.plusDays(1));

        assertThat(summary.getTotalCount()).isEqualTo(2);
        assertThat(summary.getMerchantId()).isEqualTo("merchant_001");
        // 50000 + 30000
        assertThat(summary.getTotalTransactionAmount()).isEqualByComparingTo(BigDecimal.valueOf(80000));
        assertThat(summary.getDetails()).hasSize(2);
    }

    @Test
    @DisplayName("여러 가맹점 동시 정산")
    void processSettlement_multiMerchant() {
        paymentService.approve(createApproveRequest("order_s10", "merchant_001", 50000, "idk_s10"));
        paymentService.approve(createApproveRequest("order_s11", "merchant_002", 30000, "idk_s11"));
        paymentService.approve(createApproveRequest("order_s12", "merchant_003", 20000, "idk_s12"));

        int processed = settlementService.processSettlement();

        assertThat(processed).isEqualTo(3);
        assertThat(settlementRepository.findAll()).hasSize(3);
    }
}
