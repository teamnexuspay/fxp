package com.nexuspay.fxp.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/** Applies local/mock/demo mode signaling to every Spring-managed downstream HTTP client. */
@Configuration(proxyBeanMethods = false)
public class DownstreamHttpConfiguration {

    @Bean
    RestClient.Builder downstreamRestClientBuilder(
            @Value("${fxp.downstream.mode-header:}") String modeHeader) {
        RestClient.Builder builder = RestClient.builder();
        if (!modeHeader.isBlank()) {
            builder.defaultHeader(modeHeader, "true");
        }
        return builder;
    }
}
