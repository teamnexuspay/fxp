package com.nexuspay.fxp.pricing.repository;

import com.nexuspay.fxp.pricing.entity.FxProvider;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FxProviderRepository extends JpaRepository<FxProvider, Long> {
    Optional<FxProvider> findByFinInstId(String finInstId);
}
