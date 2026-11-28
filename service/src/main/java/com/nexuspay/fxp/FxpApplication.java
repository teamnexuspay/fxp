package com.nexuspay.fxp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** FX Provider: NexusPay participant service. See the repository README for its role and flows. */
@SpringBootApplication
public class FxpApplication {

    public static void main(String[] args) {
        SpringApplication.run(FxpApplication.class, args);
    }
}
