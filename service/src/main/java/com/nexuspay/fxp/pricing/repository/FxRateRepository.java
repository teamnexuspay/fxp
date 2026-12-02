package com.nexuspay.fxp.pricing.repository;

import com.nexuspay.fxp.pricing.entity.FxProvider;
import com.nexuspay.fxp.pricing.entity.FxRate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FxRateRepository extends JpaRepository<FxRate, Long> {
    Optional<FxRate> findByFxProviderAndSourceCurrencyAndDestinationCurrencyAndActiveTrue(
        FxProvider fxProvider, String sourceCurrency, String destinationCurrency);
}
