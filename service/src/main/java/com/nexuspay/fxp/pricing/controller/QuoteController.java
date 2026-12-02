package com.nexuspay.fxp.pricing.controller;

import com.nexuspay.fxp.pricing.dto.QuoteResponse;
import com.nexuspay.fxp.pricing.service.QuoteService;
import java.math.BigDecimal;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/quotes")
public class QuoteController {

    private final QuoteService quoteService;

    public QuoteController(QuoteService quoteService) {
        this.quoteService = quoteService;
    }

    @GetMapping
    public ResponseEntity<QuoteResponse> getQuotes(
        @RequestParam("sourceCountry") String sourceCountry,
        @RequestParam("sourceCurrency") String sourceCurrency,
        @RequestParam("destinationCountry") String destinationCountry,
        @RequestParam("destinationCurrency") String destinationCurrency,
        @RequestParam("amountCurrency") String amountCurrency,
        @RequestParam("amount") BigDecimal amount,
        @RequestParam("finInstIdType") String finInstIdType,
        @RequestParam("finInstId") String finInstId
    ) {
        QuoteResponse response = quoteService.generateQuotes(
            sourceCountry,
            sourceCurrency,
            destinationCountry,
            destinationCurrency,
            amountCurrency,
            amount,
            finInstIdType,
            finInstId
        );
        return ResponseEntity.ok(response);
    }
}
