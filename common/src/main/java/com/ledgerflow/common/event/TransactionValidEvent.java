package com.ledgerflow.common.event;

import java.math.BigDecimal;
import java.time.Instant;

/** Published by the Validation Service to {@link EventTopics#VALID} once a raw payload parses cleanly. */
public record TransactionValidEvent(
        String transactionId,
        Instant validatedAt,
        int schemaVersion,
        String accountNumber,
        BigDecimal amount,
        String currency,
        String counterpartyAccountNumber,
        Instant transactionDate
) {
    public static TransactionValidEvent of(
            String transactionId,
            String accountNumber,
            BigDecimal amount,
            String currency,
            String counterpartyAccountNumber,
            Instant transactionDate
    ) {
        return new TransactionValidEvent(
                transactionId, Instant.now(), SchemaVersions.CURRENT,
                accountNumber, amount, currency, counterpartyAccountNumber, transactionDate
        );
    }
}
