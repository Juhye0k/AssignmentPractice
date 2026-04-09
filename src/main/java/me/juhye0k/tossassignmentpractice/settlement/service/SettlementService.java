package me.juhye0k.tossassignmentpractice.settlement.service;

import lombok.RequiredArgsConstructor;
import me.juhye0k.tossassignmentpractice.payment.entity.PaymentEvent;
import me.juhye0k.tossassignmentpractice.payment.repository.PaymentEventRepository;
import me.juhye0k.tossassignmentpractice.settlement.dto.MerchantSettlementSummary;
import me.juhye0k.tossassignmentpractice.settlement.dto.SettlementResponse;
import me.juhye0k.tossassignmentpractice.settlement.entity.MerchantContract;
import me.juhye0k.tossassignmentpractice.settlement.entity.Settlement;
import me.juhye0k.tossassignmentpractice.settlement.repository.MerchantContractRepository;
import me.juhye0k.tossassignmentpractice.settlement.repository.SettlementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SettlementService {

    private final SettlementRepository settlementRepository;
    private final MerchantContractRepository merchantContractRepository;
    private final PaymentEventRepository paymentEventRepository;

    // TODO (2-1): 정산 처리 메서드를 구현하세요.
    //
    // 이 메서드는 아직 정산되지 않은 PaymentEvent들을 조회하여 정산 데이터를 생성합니다.
    //
    // 요구사항:
    //  1) PaymentEvent 테이블에서 아직 Settlement이 생성되지 않은 이벤트를 조회합니다.
    //     - Settlement 테이블의 paymentEventId로 이미 처리 여부를 판단합니다.
    //  2) 각 PaymentEvent에 대해:
    //     a) merchantId로 가맹점 계약(MerchantContract)을 조회합니다.
    //        - 계약이 없으면 해당 이벤트는 건너뛰고 로그를 남깁니다.
    //     b) 수수료를 계산합니다:
    //        - 수수료 = 거래금액 × 수수료율 (소수점 이하 절삭, 즉 ROUND_DOWN)
    //        - 부가세 = vatIncluded가 true이면 수수료 × 0.1 (소수점 이하 절삭), false이면 0
    //        - 정산금액 = 거래금액 - 수수료 - 부가세
    //     c) Settlement 엔티티를 생성하여 저장합니다.
    //        - settlementDate는 PaymentEvent의 createdAt 날짜를 사용합니다.
    //        - appliedFeeRate에 계약의 수수료율을 스냅샷으로 저장합니다.
    //  3) 처리 중 개별 이벤트에서 예외가 발생하면:
    //     - 해당 이벤트만 FAILED 상태로 기록하고, 나머지는 계속 처리합니다.
    //     - 전체 배치가 실패하지 않도록 합니다.
    //  4) 처리된 정산 건수를 반환합니다.
    //
    // 힌트:
    //  - BigDecimal의 setScale과 RoundingMode.DOWN을 활용하세요.
    //  - 이미 정산된 이벤트를 중복 처리하지 않도록 주의하세요.
    @Transactional
    public int processSettlement() {
        throw new UnsupportedOperationException("TODO: 구현하세요");
    }

    // TODO (2-2): 실패한 정산 건을 재처리하는 메서드를 구현하세요.
    //
    // 요구사항:
    //  1) status가 FAILED인 Settlement을 모두 조회합니다.
    //  2) 각 Settlement에 대해:
    //     a) 원본 PaymentEvent를 조회합니다 (paymentEventId로).
    //     b) 최신 가맹점 계약으로 수수료를 다시 계산합니다.
    //     c) Settlement의 금액 필드들을 업데이트하고 status를 COMPLETED로 변경합니다.
    //  3) 재처리 중 다시 실패한 건은 FAILED 상태를 유지합니다.
    //  4) 재처리된 건수를 반환합니다.
    //
    // 힌트:
    //  - Settlement 엔티티에 재계산 결과를 반영하는 메서드를 추가해야 할 수 있습니다.
    @Transactional
    public int retryFailedSettlements() {
        throw new UnsupportedOperationException("TODO: 구현하세요");
    }

    // TODO (2-3): 가맹점별 정산 요약 조회를 구현하세요.
    //
    // 요구사항:
    //  1) merchantId와 기간(from, to)으로 정산 내역을 조회합니다.
    //  2) COMPLETED 상태인 정산 건만 집계에 포함합니다.
    //  3) MerchantSettlementSummary를 구성하여 반환합니다:
    //     - totalCount: 정산 건수
    //     - totalTransactionAmount: 거래 금액 합계
    //     - totalFeeAmount: 수수료 합계
    //     - totalVatAmount: 부가세 합계
    //     - totalSettlementAmount: 정산 금액 합계
    //     - details: 개별 정산 내역 리스트
    @Transactional(readOnly = true)
    public MerchantSettlementSummary getMerchantSummary(String merchantId, LocalDate from, LocalDate to) {
        throw new UnsupportedOperationException("TODO: 구현하세요");
    }
}
