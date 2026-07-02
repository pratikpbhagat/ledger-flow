package com.ledgerflow.common.event;

import java.time.Instant;
import java.util.Map;

/**
 * Published by the Ingestion Service to {@link EventTopics#RAW}. Ingestion assigns
 * {@code transactionId} but performs no structural validation, so {@code payload} is kept
 * loosely typed - it may be missing fields or contain malformed values. The Validation Service
 * is the first stage that interprets it strictly.
 */
public record TransactionRawEvent(
        String transactionId,
        Instant ingestedAt,
        int schemaVersion,
        Map<String, Object> payload
) {
    public TransactionRawEvent {
        if (transactionId == null || transactionId.isBlank()) {
            throw new IllegalArgumentException("transactionId is required");
        }
    }

    public static TransactionRawEvent of(String transactionId, Map<String, Object> payload) {
        return new TransactionRawEvent(transactionId, Instant.now(), SchemaVersions.CURRENT, payload);
    }
}
