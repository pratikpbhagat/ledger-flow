package com.ledgerflow.common.event;

import java.math.BigDecimal;
import java.time.Instant;

/** Published by the Reconciliation Service to {@link EventTopics#RECONCILED} after final matching against the ledger. */
public record TransactionReconciledEvent(
        String transactionId,
        Instant reconciledAt,
        int schemaVersion,
        ReconciliationStatus status,
        String discrepancyDetail,
        BigDecimal amountUsd
) {
    public static TransactionReconciledEvent of(
            String transactionId, ReconciliationStatus status, String discrepancyDetail, BigDecimal amountUsd
    ) {
        return new TransactionReconciledEvent(
                transactionId, Instant.now(), SchemaVersions.CURRENT, status, discrepancyDetail, amountUsd
        );
    }
}
