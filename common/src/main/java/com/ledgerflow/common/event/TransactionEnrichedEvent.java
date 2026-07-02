package com.ledgerflow.common.event;

import java.math.BigDecimal;
import java.time.Instant;

/** Published by the Enrichment Service to {@link EventTopics#ENRICHED} after resolving account and FX reference data. */
public record TransactionEnrichedEvent(
        String transactionId,
        Instant enrichedAt,
        int schemaVersion,
        Long accountId,
        String accountNumber,
        BigDecimal amount,
        String currency,
        BigDecimal amountUsd,
        String counterpartyAccountNumber,
        Instant transactionDate
) {
    public static TransactionEnrichedEvent of(
            String transactionId,
            Long accountId,
            String accountNumber,
            BigDecimal amount,
            String currency,
            BigDecimal amountUsd,
            String counterpartyAccountNumber,
            Instant transactionDate
    ) {
        return new TransactionEnrichedEvent(
                transactionId, Instant.now(), SchemaVersions.CURRENT,
                accountId, accountNumber, amount, currency, amountUsd, counterpartyAccountNumber, transactionDate
        );
    }
}
