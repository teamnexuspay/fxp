package com.nexuspay.fxp.pricing.service;

import com.nexuspay.fxp.pricing.dto.ChargesAmount;
import com.nexuspay.fxp.pricing.dto.CreditorAccountAmount;
import com.nexuspay.fxp.pricing.dto.CreditorAgent;
import com.nexuspay.fxp.pricing.dto.CreditorInterbankSettlementAmount;
import com.nexuspay.fxp.pricing.dto.DebtorAgent;
import com.nexuspay.fxp.pricing.dto.DebtorInterbankSettlementAmount;
import com.nexuspay.fxp.pricing.dto.IntermediaryAgent;
import com.nexuspay.fxp.pricing.dto.IntermediaryAgentAccount;
import com.nexuspay.fxp.pricing.dto.Quote;
import com.nexuspay.fxp.pricing.dto.QuoteResponse;
import com.nexuspay.fxp.pricing.entity.FxProvider;
import com.nexuspay.fxp.pricing.entity.FxQuote;
import com.nexuspay.fxp.pricing.entity.FxQuoteRequest;
import com.nexuspay.fxp.pricing.entity.FxRate;
import com.nexuspay.fxp.pricing.entity.PspFee;
import com.nexuspay.fxp.pricing.entity.PspRelationship;
import com.nexuspay.fxp.pricing.entity.QuoteStatus;
import com.nexuspay.fxp.pricing.entity.SapDetails;
import com.nexuspay.fxp.pricing.exception.QuoteException;
import com.nexuspay.fxp.pricing.repository.FxProviderRepository;
import com.nexuspay.fxp.pricing.repository.FxQuoteRepository;
import com.nexuspay.fxp.pricing.repository.FxQuoteRequestRepository;
import com.nexuspay.fxp.pricing.repository.FxRateRepository;
import com.nexuspay.fxp.pricing.repository.PspFeeRepository;
import com.nexuspay.fxp.pricing.repository.PspRelationshipRepository;
import com.nexuspay.fxp.pricing.repository.SapDetailsRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuoteService {

    private final FxProviderRepository fxProviderRepository;
    private final FxRateRepository fxRateRepository;
    private final SapDetailsRepository sapDetailsRepository;
    private final PspRelationshipRepository pspRelationshipRepository;
    private final PspFeeRepository pspFeeRepository;
    private final FxQuoteRequestRepository fxQuoteRequestRepository;
    private final FxQuoteRepository fxQuoteRepository;
    private final FxRateSimulationService fxRateSimulationService;
    private final QuoteCalculationService quoteCalculationService;

    public QuoteService(
        FxProviderRepository fxProviderRepository,
        FxRateRepository fxRateRepository,
        SapDetailsRepository sapDetailsRepository,
        PspRelationshipRepository pspRelationshipRepository,
        PspFeeRepository pspFeeRepository,
        FxQuoteRequestRepository fxQuoteRequestRepository,
        FxQuoteRepository fxQuoteRepository,
        FxRateSimulationService fxRateSimulationService,
        QuoteCalculationService quoteCalculationService
    ) {
        this.fxProviderRepository = fxProviderRepository;
        this.fxRateRepository = fxRateRepository;
        this.sapDetailsRepository = sapDetailsRepository;
        this.pspRelationshipRepository = pspRelationshipRepository;
        this.pspFeeRepository = pspFeeRepository;
        this.fxQuoteRequestRepository = fxQuoteRequestRepository;
        this.fxQuoteRepository = fxQuoteRepository;
        this.fxRateSimulationService = fxRateSimulationService;
        this.quoteCalculationService = quoteCalculationService;
    }

    @Transactional
    public QuoteResponse generateQuotes(
        String sourceCountry,
        String sourceCurrency,
        String destinationCountry,
        String destinationCurrency,
        String amountCurrency,
        BigDecimal amount,
        String finInstIdType,
        String finInstId
    ) {
        validateInputs(sourceCurrency, destinationCurrency, amountCurrency, amount);

        List<PspRelationship> relationships = pspRelationshipRepository
            .findByPspFinInstIdTypeAndPspFinInstIdAndActiveTrue(finInstIdType, finInstId);

        if (relationships.isEmpty()) {
            throw new QuoteException(
                HttpStatus.NOT_FOUND,
                "NO_ELIGIBLE_FXP",
                "No eligible FX Providers found for the requesting PSP."
            );
        }

        List<EligibleProviderContext> eligibleContexts = new ArrayList<>();

        for (PspRelationship rel : relationships) {
            FxProvider provider = rel.getFxProvider();
            if (!provider.isActive()) {
                continue;
            }

            Optional<FxRate> rateOpt = fxRateRepository
                .findByFxProviderAndSourceCurrencyAndDestinationCurrencyAndActiveTrue(provider, sourceCurrency, destinationCurrency);
            if (rateOpt.isEmpty()) {
                continue;
            }

            Optional<SapDetails> sapOpt = sapDetailsRepository
                .findByFxProviderAndSourceCountryAndSourceCurrencyAndDestinationCountryAndDestinationCurrency(
                    provider, sourceCountry, sourceCurrency, destinationCountry, destinationCurrency);
            if (sapOpt.isEmpty()) {
                continue;
            }

            Optional<PspFee> feeOpt = pspFeeRepository
                .findByFxProviderAndDestinationCountryAndDestinationCurrencyAndActiveTrue(provider, destinationCountry, destinationCurrency);
            if (feeOpt.isEmpty()) {
                continue;
            }

            eligibleContexts.add(new EligibleProviderContext(provider, rateOpt.get(), sapOpt.get(), feeOpt.get()));
        }

        if (eligibleContexts.isEmpty()) {
            throw new QuoteException(
                HttpStatus.NOT_FOUND,
                "NO_ELIGIBLE_FXP",
                "No eligible FX Providers found for the requesting PSP."
            );
        }

        String quoteRequestId = UUID.randomUUID().toString();
        Instant now = Instant.now();

        FxQuoteRequest quoteRequest = new FxQuoteRequest(
            quoteRequestId,
            finInstId,
            sourceCountry,
            sourceCurrency,
            destinationCountry,
            destinationCurrency,
            amountCurrency,
            amount,
            now
        );
        fxQuoteRequestRepository.save(quoteRequest);

        List<Quote> quoteDtos = new ArrayList<>();

        for (EligibleProviderContext ctx : eligibleContexts) {
            FxProvider provider = ctx.provider();
            BigDecimal baseRate = ctx.rate().getBaseExchangeRate();
            BigDecimal simulatedRate = fxRateSimulationService.simulateRate(baseRate);

            QuoteCalculationResult calcResult = quoteCalculationService.calculateAmounts(
                sourceCurrency,
                destinationCurrency,
                amountCurrency,
                amount,
                simulatedRate,
                ctx.fee().getFeeAmount()
            );

            String quoteId = UUID.randomUUID().toString();
            Instant issuedDateTime = now;
            Instant expiryDateTime = issuedDateTime.plusSeconds(60);

            FxQuote fxQuote = new FxQuote(
                quoteId,
                quoteRequestId,
                provider,
                simulatedRate,
                calcResult.sourceAmount(),
                calcResult.destinationInterbankAmount(),
                calcResult.destinationPspFee(),
                calcResult.beneficiaryAmount(),
                issuedDateTime,
                expiryDateTime,
                QuoteStatus.ACTIVE
            );
            fxQuoteRepository.save(fxQuote);

            SapDetails sap = ctx.sap();

            Quote quoteDto = new Quote(
                quoteId,
                issuedDateTime,
                expiryDateTime,
                provider.getFinInstIdType(),
                provider.getFinInstId(),
                simulatedRate,
                new DebtorAgent(
                    new DebtorInterbankSettlementAmount(
                        calcResult.sourceAmount(),
                        sourceCurrency,
                        false
                    )
                ),
                new IntermediaryAgent(sap.getSourceSapBic()),
                new IntermediaryAgentAccount(sap.getSourceFxpAccount()),
                new IntermediaryAgent(sap.getDestinationSapBic()),
                new IntermediaryAgentAccount(sap.getDestinationFxpAccount()),
                new CreditorAgent(
                    new CreditorInterbankSettlementAmount(calcResult.destinationInterbankAmount(), destinationCurrency),
                    new ChargesAmount(calcResult.destinationPspFee(), destinationCurrency),
                    new CreditorAccountAmount(calcResult.beneficiaryAmount(), destinationCurrency)
                )
            );

            quoteDtos.add(quoteDto);
        }

        return new QuoteResponse(
            sourceCountry,
            sourceCurrency,
            destinationCountry,
            destinationCurrency,
            amountCurrency,
            amount,
            quoteRequestId,
            quoteDtos
        );
    }

    private void validateInputs(
        String sourceCurrency,
        String destinationCurrency,
        String amountCurrency,
        BigDecimal amount
    ) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new QuoteException(
                HttpStatus.BAD_REQUEST,
                "INVALID_AMOUNT",
                "Amount must be greater than zero"
            );
        }

        validateCurrencyCode(sourceCurrency, "sourceCurrency");
        validateCurrencyCode(destinationCurrency, "destinationCurrency");
        validateCurrencyCode(amountCurrency, "amountCurrency");

        if (!amountCurrency.equalsIgnoreCase(sourceCurrency) && !amountCurrency.equalsIgnoreCase(destinationCurrency)) {
            throw new QuoteException(
                HttpStatus.BAD_REQUEST,
                "INVALID_AMOUNT_CURRENCY",
                "amountCurrency must be equal to sourceCurrency or destinationCurrency"
            );
        }
    }

    private void validateCurrencyCode(String currencyCode, String fieldName) {
        if (currencyCode == null || currencyCode.trim().length() != 3) {
            throw new QuoteException(
                HttpStatus.BAD_REQUEST,
                "INVALID_CURRENCY",
                "Invalid currency code for " + fieldName + ": " + currencyCode
            );
        }
        try {
            Currency.getInstance(currencyCode.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new QuoteException(
                HttpStatus.BAD_REQUEST,
                "INVALID_CURRENCY",
                "Invalid currency code for " + fieldName + ": " + currencyCode
            );
        }
    }

    @Transactional(readOnly = true)
    public FxQuote getQuoteAndCheckExpiry(String quoteId) {
        FxQuote quote = fxQuoteRepository.findByQuoteId(quoteId)
            .orElseThrow(() -> new QuoteException(
                HttpStatus.NOT_FOUND,
                "QUOTE_NOT_FOUND",
                "Quote not found for id: " + quoteId
            ));

        if (Instant.now().isAfter(quote.getExpiryDateTime()) || Instant.now().equals(quote.getExpiryDateTime())) {
            quote.setStatus(QuoteStatus.EXPIRED);
            throw new QuoteException(
                HttpStatus.BAD_REQUEST,
                "QUOTE_EXPIRED",
                "Quote has expired: " + quoteId
            );
        }

        return quote;
    }

    private record EligibleProviderContext(
        FxProvider provider,
        FxRate rate,
        SapDetails sap,
        PspFee fee
    ) {}
}
