package com.ledgerflow.rejection;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"com.ledgerflow.rejection", "com.ledgerflow.common"})
public class RejectionHandlerServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(RejectionHandlerServiceApplication.class, args);
    }
}
