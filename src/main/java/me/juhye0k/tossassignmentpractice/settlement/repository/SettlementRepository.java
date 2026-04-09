package me.juhye0k.tossassignmentpractice.settlement.repository;

import me.juhye0k.tossassignmentpractice.settlement.entity.Settlement;
import me.juhye0k.tossassignmentpractice.settlement.entity.SettlementStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SettlementRepository extends JpaRepository<Settlement, Long> {

    boolean existsByPaymentEventId(Long paymentEventId);

    List<Settlement> findByMerchantIdAndSettlementDate(String merchantId, LocalDate settlementDate);

    List<Settlement> findByStatus(SettlementStatus status);

    @Query("SELECT s FROM Settlement s WHERE s.merchantId = :merchantId " +
            "AND s.settlementDate BETWEEN :from AND :to")
    List<Settlement> findByMerchantIdAndDateRange(
            @Param("merchantId") String merchantId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    Optional<Settlement> findByPaymentEventId(Long paymentEventId);
}
