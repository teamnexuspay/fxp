package com.nexuspay.fxp.pricing.repository;

import com.nexuspay.fxp.pricing.entity.FxProvider;
import com.nexuspay.fxp.pricing.entity.PspRelationship;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PspRelationshipRepository extends JpaRepository<PspRelationship, Long> {
    List<PspRelationship> findByPspFinInstIdTypeAndPspFinInstIdAndActiveTrue(
        String pspFinInstIdType, String pspFinInstId);

    Optional<PspRelationship> findByPspFinInstIdTypeAndPspFinInstIdAndFxProviderAndActiveTrue(
        String pspFinInstIdType, String pspFinInstId, FxProvider fxProvider);
}
