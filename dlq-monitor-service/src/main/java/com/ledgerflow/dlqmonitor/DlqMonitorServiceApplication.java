package com.ledgerflow.dlqmonitor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"com.ledgerflow.dlqmonitor", "com.ledgerflow.common"})
public class DlqMonitorServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(DlqMonitorServiceApplication.class, args);
    }
}
