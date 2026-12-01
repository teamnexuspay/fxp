package com.nexuspay.fxp.pricing;

import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/fxp/rates")
public class RateController {

    private final RateService rateService;

    public RateController(RateService rateService) {
        this.rateService = rateService;
    }

    @GetMapping
    public List<FxRate> getRates(

            @RequestParam String sourceCurrency,

            @RequestParam String destinationCurrency,

            @RequestParam(required = false) String provider

    ) {

        return rateService.getRates(
                sourceCurrency,
                destinationCurrency,
                provider
        );
    }
}