package com.nexuspay.fxp.pricing.publish;

import com.nexuspay.fxp.pricing.entity.FxProvider;
import com.nexuspay.fxp.pricing.entity.SapDetails;
import com.nexuspay.fxp.pricing.repository.FxProviderRepository;
import com.nexuspay.fxp.pricing.repository.FxRateRepository;
import com.nexuspay.fxp.pricing.repository.SapDetailsRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * The rate book from the pricing tables (seeded by {@code PricingDataInitializer}): this FXP's active rates, one line per
 * SAP corridor. Which seeded provider "we" are is {@code fxp.provider-bic}.
 */
@Component
public class JpaRateBook implements RateBook {

    private final String providerBic;
    private final FxProviderRepository providers;
    private final FxRateRepository rates;
    private final SapDetailsRepository saps;

    public JpaRateBook(@Value("${fxp.provider-bic:ATLSGB2LXXX}") String providerBic, FxProviderRepository providers,
                       FxRateRepository rates, SapDetailsRepository saps) {
        this.providerBic = providerBic;
        this.providers = providers;
        this.rates = rates;
        this.saps = saps;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Line> lines() {
        FxProvider me = providers.findByFinInstId(providerBic).orElse(null);
        if (me == null) {
            return List.of();
        }
        List<Line> out = new ArrayList<>();
        for (SapDetails s : saps.findAll()) {
            if (!providerBic.equals(s.getFxProvider().getFinInstId())) {
                continue;
            }
            rates.findByFxProviderAndSourceCurrencyAndDestinationCurrencyAndActiveTrue(me, s.getSourceCurrency(), s.getDestinationCurrency())
                    .ifPresent(r -> out.add(new Line(s.getSourceCountry(), s.getSourceCurrency(), s.getDestinationCountry(),
                            s.getDestinationCurrency(), s.getSourceFxpAccount(), s.getDestinationFxpAccount(), r.getBaseExchangeRate())));
        }
        return out;
    }
}
