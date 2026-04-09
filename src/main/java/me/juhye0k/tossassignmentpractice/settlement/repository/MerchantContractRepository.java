package me.juhye0k.tossassignmentpractice.settlement.repository;

import me.juhye0k.tossassignmentpractice.settlement.entity.MerchantContract;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MerchantContractRepository extends JpaRepository<MerchantContract, Long> {

    Optional<MerchantContract> findByMerchantId(String merchantId);
}
