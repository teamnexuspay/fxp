package com.nexuspay.fxp.pricing.repository;

import com.nexuspay.fxp.pricing.entity.FxProvider;
import com.nexuspay.fxp.pricing.entity.SapDetails;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SapDetailsRepository extends JpaRepository<SapDetails, Long> {
    Optional<SapDetails> findByFxProviderAndSourceCountryAndSourceCurrencyAndDestinationCountryAndDestinationCurrency(
        FxProvider fxProvider, String sourceCountry, String sourceCurrency, String destinationCountry, String destinationCurrency);
}
