package com.nexuspay.fxp.pricing.repository;

import com.nexuspay.fxp.pricing.entity.FxProvider;
import com.nexuspay.fxp.pricing.entity.PspFee;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PspFeeRepository extends JpaRepository<PspFee, Long> {
    Optional<PspFee> findByFxProviderAndDestinationCountryAndDestinationCurrencyAndActiveTrue(
        FxProvider fxProvider, String destinationCountry, String destinationCurrency);
}
