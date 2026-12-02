package com.nexuspay.fxp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/** FX Provider: NexusPay participant service. See the repository README for its role and flows. */
@SpringBootApplication
@EnableJpaRepositories("com.nexuspay.fxp.pricing.repository")
public class FxpApplication {

    public static void main(String[] args) {
        SpringApplication.run(FxpApplication.class, args);
    }
}
