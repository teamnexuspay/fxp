package com.nexuspay.fxp.pricing.config;

import com.nexuspay.fxp.pricing.entity.FxProvider;
import com.nexuspay.fxp.pricing.entity.FxRate;
import com.nexuspay.fxp.pricing.entity.PspFee;
import com.nexuspay.fxp.pricing.entity.PspRelationship;
import com.nexuspay.fxp.pricing.entity.SapDetails;
import com.nexuspay.fxp.pricing.repository.FxProviderRepository;
import com.nexuspay.fxp.pricing.repository.FxRateRepository;
import com.nexuspay.fxp.pricing.repository.PspFeeRepository;
import com.nexuspay.fxp.pricing.repository.PspRelationshipRepository;
import com.nexuspay.fxp.pricing.repository.SapDetailsRepository;
import java.math.BigDecimal;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class PricingDataInitializer implements CommandLineRunner {

    private final FxProviderRepository fxProviderRepository;
    private final FxRateRepository fxRateRepository;
    private final SapDetailsRepository sapDetailsRepository;
    private final PspRelationshipRepository pspRelationshipRepository;
    private final PspFeeRepository pspFeeRepository;

    public PricingDataInitializer(
        FxProviderRepository fxProviderRepository,
        FxRateRepository fxRateRepository,
        SapDetailsRepository sapDetailsRepository,
        PspRelationshipRepository pspRelationshipRepository,
        PspFeeRepository pspFeeRepository
    ) {
        this.fxProviderRepository = fxProviderRepository;
        this.fxRateRepository = fxRateRepository;
        this.sapDetailsRepository = sapDetailsRepository;
        this.pspRelationshipRepository = pspRelationshipRepository;
        this.pspFeeRepository = pspFeeRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (fxProviderRepository.count() > 0) {
            return;
        }

        // 1. Atlas FX
        FxProvider atlas = fxProviderRepository.save(new FxProvider("Atlas FX", "BICFI", "ATLSGB2LXXX", true));
        seedProviderData(
            atlas,
            "FXPEUR0001", "FXPSGD0001", "FXPUSD0001", "FXPINR0001",
            new BigDecimal("1.40452123"), new BigDecimal("1.08612574"), new BigDecimal("100.62017700"), new BigDecimal("71.66149200"), new BigDecimal("92.71780700"),
            new BigDecimal("0.67"), new BigDecimal("0.50"), new BigDecimal("10.00")
        );

        // 2. Borealis Markets
        FxProvider borealis = fxProviderRepository.save(new FxProvider("Borealis Markets", "BICFI", "BORLGB2LXXX", true));
        seedProviderData(
            borealis,
            "FXPEUR0002", "FXPSGD0002", "FXPUSD0002", "FXPINR0002",
            new BigDecimal("1.40381918"), new BigDecimal("1.08558284"), new BigDecimal("100.56988200"), new BigDecimal("71.62567200"), new BigDecimal("92.67146200"),
            new BigDecimal("0.75"), new BigDecimal("0.50"), new BigDecimal("10.00")
        );

        // 3. Cobalt Currency
        FxProvider cobalt = fxProviderRepository.save(new FxProvider("Cobalt Currency", "BICFI", "COBLGB2LXXX", true));
        seedProviderData(
            cobalt,
            "FXPEUR0003", "FXPSGD0003", "FXPUSD0003", "FXPINR0003",
            new BigDecimal("1.40480205"), new BigDecimal("1.08634290"), new BigDecimal("100.64029500"), new BigDecimal("71.67582000"), new BigDecimal("92.73634500"),
            new BigDecimal("0.60"), new BigDecimal("0.50"), new BigDecimal("10.00")
        );
    }

    private void seedProviderData(
        FxProvider provider,
        String eurAccount, String sgdAccount, String usdAccount, String inrAccount,
        BigDecimal rateEurSgd, BigDecimal rateEurUsd, BigDecimal rateEurInr, BigDecimal rateSgdInr, BigDecimal rateUsdInr,
        BigDecimal feeSgd, BigDecimal feeUsd, BigDecimal feeInr
    ) {
        // Rates (5 pairs)
        fxRateRepository.save(new FxRate(provider, "EUR", "SGD", rateEurSgd, true));
        fxRateRepository.save(new FxRate(provider, "EUR", "USD", rateEurUsd, true));
        fxRateRepository.save(new FxRate(provider, "EUR", "INR", rateEurInr, true));
        fxRateRepository.save(new FxRate(provider, "SGD", "INR", rateSgdInr, true));
        fxRateRepository.save(new FxRate(provider, "USD", "INR", rateUsdInr, true));

        // SAP Details (5 pairs)
        // EUR -> SGD
        sapDetailsRepository.save(new SapDetails(provider, "DE", "EUR", "SRCSDEFFXXX", eurAccount, "SG", "SGD", "DSTSSGSGXXX", sgdAccount));
        // EUR -> USD
        sapDetailsRepository.save(new SapDetails(provider, "DE", "EUR", "SRCSDEFFXXX", eurAccount, "US", "USD", "DSTSUSUSXXX", usdAccount));
        // EUR -> INR
        sapDetailsRepository.save(new SapDetails(provider, "DE", "EUR", "SRCSDEFFXXX", eurAccount, "IN", "INR", "DSTSININXXX", inrAccount));
        // SGD -> INR
        sapDetailsRepository.save(new SapDetails(provider, "SG", "SGD", "SRCSSGSGXXX", sgdAccount, "IN", "INR", "DSTSININXXX", inrAccount));
        // USD -> INR
        sapDetailsRepository.save(new SapDetails(provider, "US", "USD", "SRCSUSUSXXX", usdAccount, "IN", "INR", "DSTSININXXX", inrAccount));

        // PSP Fees (3 destination currencies)
        pspFeeRepository.save(new PspFee(provider, "SG", "SGD", feeSgd, true));
        pspFeeRepository.save(new PspFee(provider, "US", "USD", feeUsd, true));
        pspFeeRepository.save(new PspFee(provider, "IN", "INR", feeInr, true));

        // PSP Relationship
        pspRelationshipRepository.save(new PspRelationship("BICFI", "SRCPDEFFXXX", provider, true));
    }
}
