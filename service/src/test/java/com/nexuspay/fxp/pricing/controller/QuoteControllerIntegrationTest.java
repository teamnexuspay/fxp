package com.nexuspay.fxp.pricing.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexuspay.fxp.pricing.dto.Quote;
import com.nexuspay.fxp.pricing.dto.QuoteResponse;
import com.nexuspay.fxp.pricing.entity.FxProvider;
import com.nexuspay.fxp.pricing.entity.FxRate;
import com.nexuspay.fxp.pricing.repository.FxProviderRepository;
import com.nexuspay.fxp.pricing.repository.FxRateRepository;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class QuoteControllerIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper()
        .registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());

    @Autowired
    private FxProviderRepository fxProviderRepository;

    @Autowired
    private FxRateRepository fxRateRepository;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void testGetQuotesSourceAmountFixedSuccess() throws Exception {
        MvcResult mvcResult = mockMvc.perform(get("/v1/quotes")
                .param("sourceCountry", "DE")
                .param("sourceCurrency", "EUR")
                .param("destinationCountry", "SG")
                .param("destinationCurrency", "SGD")
                .param("amountCurrency", "EUR")
                .param("amount", "98.50")
                .param("finInstIdType", "BICFI")
                .param("finInstId", "SRCPDEFFXXX"))
            .andExpect(status().isOk())
            .andReturn();

        QuoteResponse body = objectMapper.readValue(
            mvcResult.getResponse().getContentAsString(), QuoteResponse.class);

        assertNotNull(body);
        assertEquals("DE", body.sourceCountry());
        assertEquals("EUR", body.sourceCurrency());
        assertEquals("SG", body.destinationCountry());
        assertEquals("SGD", body.destinationCurrency());
        assertEquals("EUR", body.amountCurrency());
        assertEquals(0, body.amount().compareTo(new BigDecimal("98.50")));
        assertNotNull(body.quoteRequestId());

        List<Quote> quotes = body.quotes();
        assertEquals(3, quotes.size(), "Should return 3 quotes for the 3 dummy providers");

        Set<String> providerIds = new HashSet<>();
        Set<String> quoteIds = new HashSet<>();

        for (Quote q : quotes) {
            providerIds.add(q.fxpFinInstId());
            quoteIds.add(q.quoteId());

            assertNotNull(q.issuedDateTime());
            assertNotNull(q.expiryDateTime());
            assertEquals(60, q.expiryDateTime().getEpochSecond() - q.issuedDateTime().getEpochSecond(), "Expiry must be 60s after issuance");

            assertNotNull(q.debtorAgent());
            assertEquals(0, q.debtorAgent().interbankSettlementAmount().amount().compareTo(new BigDecimal("98.50")));
            assertEquals("EUR", q.debtorAgent().interbankSettlementAmount().currency());

            assertNotNull(q.creditorAgent());
            assertEquals("SGD", q.creditorAgent().interbankSettlementAmount().currency());
            assertEquals("SGD", q.creditorAgent().chargesAmount().currency());
            assertEquals("SGD", q.creditorAgent().creditorAccountAmount().currency());

            BigDecimal calculatedInterbank = q.creditorAgent().creditorAccountAmount().amount()
                .add(q.creditorAgent().chargesAmount().amount());
            assertEquals(0, q.creditorAgent().interbankSettlementAmount().amount().compareTo(calculatedInterbank));
        }

        assertEquals(3, providerIds.size(), "Quotes should be from 3 distinct providers");
        assertEquals(3, quoteIds.size(), "All quote IDs must be unique");

        assertTrue(providerIds.contains("ATLSGB2LXXX"));
        assertTrue(providerIds.contains("BORLGB2LXXX"));
        assertTrue(providerIds.contains("COBLGB2LXXX"));
    }

    @Test
    void testGetQuotesDestinationAmountFixedSuccess() throws Exception {
        MvcResult mvcResult = mockMvc.perform(get("/v1/quotes")
                .param("sourceCountry", "DE")
                .param("sourceCurrency", "EUR")
                .param("destinationCountry", "SG")
                .param("destinationCurrency", "SGD")
                .param("amountCurrency", "SGD")
                .param("amount", "135.00")
                .param("finInstIdType", "BICFI")
                .param("finInstId", "SRCPDEFFXXX"))
            .andExpect(status().isOk())
            .andReturn();

        QuoteResponse body = objectMapper.readValue(
            mvcResult.getResponse().getContentAsString(), QuoteResponse.class);

        assertNotNull(body);
        assertEquals("SGD", body.amountCurrency());
        assertEquals(0, body.amount().compareTo(new BigDecimal("135.00")));

        List<Quote> quotes = body.quotes();
        assertEquals(3, quotes.size());

        for (Quote q : quotes) {
            assertEquals(0, q.creditorAgent().creditorAccountAmount().amount().compareTo(new BigDecimal("135.00")));
        }
    }

    @Test
    void testConsecutiveRequestsGenerateNewQuoteAndRequestIdsAndRates() throws Exception {
        MvcResult result1 = mockMvc.perform(get("/v1/quotes")
                .param("sourceCountry", "DE")
                .param("sourceCurrency", "EUR")
                .param("destinationCountry", "SG")
                .param("destinationCurrency", "SGD")
                .param("amountCurrency", "EUR")
                .param("amount", "98.50")
                .param("finInstIdType", "BICFI")
                .param("finInstId", "SRCPDEFFXXX"))
            .andExpect(status().isOk())
            .andReturn();

        MvcResult result2 = mockMvc.perform(get("/v1/quotes")
                .param("sourceCountry", "DE")
                .param("sourceCurrency", "EUR")
                .param("destinationCountry", "SG")
                .param("destinationCurrency", "SGD")
                .param("amountCurrency", "EUR")
                .param("amount", "98.50")
                .param("finInstIdType", "BICFI")
                .param("finInstId", "SRCPDEFFXXX"))
            .andExpect(status().isOk())
            .andReturn();

        QuoteResponse body1 = objectMapper.readValue(result1.getResponse().getContentAsString(), QuoteResponse.class);
        QuoteResponse body2 = objectMapper.readValue(result2.getResponse().getContentAsString(), QuoteResponse.class);

        assertNotEquals(body1.quoteRequestId(), body2.quoteRequestId(), "Quote request IDs must be unique per request");

        Set<String> request1QuoteIds = new HashSet<>();
        body1.quotes().forEach(q -> request1QuoteIds.add(q.quoteId()));

        Set<String> request2QuoteIds = new HashSet<>();
        body2.quotes().forEach(q -> request2QuoteIds.add(q.quoteId()));

        for (String qId : request2QuoteIds) {
            assertFalse(request1QuoteIds.contains(qId), "Quote IDs from consecutive requests must not overlap");
        }

        FxProvider atlas = fxProviderRepository.findByFinInstId("ATLSGB2LXXX").orElseThrow();
        FxRate atlasRate = fxRateRepository.findByFxProviderAndSourceCurrencyAndDestinationCurrencyAndActiveTrue(atlas, "EUR", "SGD").orElseThrow();
        assertEquals(0, atlasRate.getBaseExchangeRate().compareTo(new BigDecimal("1.40452123")));
    }

    @Test
    void testUnknownPspReturns404() throws Exception {
        MvcResult mvcResult = mockMvc.perform(get("/v1/quotes")
                .param("sourceCountry", "DE")
                .param("sourceCurrency", "EUR")
                .param("destinationCountry", "SG")
                .param("destinationCurrency", "SGD")
                .param("amountCurrency", "EUR")
                .param("amount", "98.50")
                .param("finInstIdType", "BICFI")
                .param("finInstId", "UNKNOWN_PSP"))
            .andExpect(status().isNotFound())
            .andReturn();

        assertTrue(mvcResult.getResponse().getContentAsString().contains("NO_ELIGIBLE_FXP"));
    }

    @Test
    void testInvalidCurrencyReturns400() throws Exception {
        mockMvc.perform(get("/v1/quotes")
                .param("sourceCountry", "DE")
                .param("sourceCurrency", "INVALID")
                .param("destinationCountry", "SG")
                .param("destinationCurrency", "SGD")
                .param("amountCurrency", "EUR")
                .param("amount", "98.50")
                .param("finInstIdType", "BICFI")
                .param("finInstId", "SRCPDEFFXXX"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void testInvalidAmountReturns400() throws Exception {
        mockMvc.perform(get("/v1/quotes")
                .param("sourceCountry", "DE")
                .param("sourceCurrency", "EUR")
                .param("destinationCountry", "SG")
                .param("destinationCurrency", "SGD")
                .param("amountCurrency", "EUR")
                .param("amount", "-10.00")
                .param("finInstIdType", "BICFI")
                .param("finInstId", "SRCPDEFFXXX"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void testInactiveProviderExcluded() throws Exception {
        FxProvider atlas = fxProviderRepository.findByFinInstId("ATLSGB2LXXX").orElseThrow();
        atlas.setActive(false);
        fxProviderRepository.save(atlas);

        try {
            MvcResult mvcResult = mockMvc.perform(get("/v1/quotes")
                    .param("sourceCountry", "DE")
                    .param("sourceCurrency", "EUR")
                    .param("destinationCountry", "SG")
                    .param("destinationCurrency", "SGD")
                    .param("amountCurrency", "EUR")
                    .param("amount", "98.50")
                    .param("finInstIdType", "BICFI")
                    .param("finInstId", "SRCPDEFFXXX"))
                .andExpect(status().isOk())
                .andReturn();

            QuoteResponse body = objectMapper.readValue(
                mvcResult.getResponse().getContentAsString(), QuoteResponse.class);

            List<Quote> quotes = body.quotes();
            assertEquals(2, quotes.size(), "Should return only 2 quotes when 1 provider is inactive");
            for (Quote q : quotes) {
                assertNotEquals("ATLSGB2LXXX", q.fxpFinInstId(), "Inactive provider ATLSGB2LXXX should be excluded");
            }
        } finally {
            atlas.setActive(true);
            fxProviderRepository.save(atlas);
        }
    }
}
