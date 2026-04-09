package me.juhye0k.tossassignmentpractice.settlement.controller;

import lombok.RequiredArgsConstructor;
import me.juhye0k.tossassignmentpractice.settlement.dto.MerchantSettlementSummary;
import me.juhye0k.tossassignmentpractice.settlement.service.SettlementService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/settlements")
@RequiredArgsConstructor
public class SettlementController {

    private final SettlementService settlementService;

    /**
     * 정산 실행 (미정산 PaymentEvent 처리)
     *
     * 실제 환경에서는 배치로 실행되지만, 과제에서는 API로 트리거합니다.
     */
    @PostMapping("/process")
    public ResponseEntity<Map<String, Object>> processSettlement() {
        int count = settlementService.processSettlement();
        return ResponseEntity.ok(Map.of(
                "message", "정산 처리 완료",
                "processedCount", count
        ));
    }

    /**
     * 실패한 정산 재처리
     */
    @PostMapping("/retry")
    public ResponseEntity<Map<String, Object>> retryFailed() {
        int count = settlementService.retryFailedSettlements();
        return ResponseEntity.ok(Map.of(
                "message", "재처리 완료",
                "retriedCount", count
        ));
    }

    /**
     * 가맹점별 정산 요약 조회
     */
    @GetMapping("/merchants/{merchantId}/summary")
    public ResponseEntity<MerchantSettlementSummary> getMerchantSummary(
            @PathVariable String merchantId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(settlementService.getMerchantSummary(merchantId, from, to));
    }
}
