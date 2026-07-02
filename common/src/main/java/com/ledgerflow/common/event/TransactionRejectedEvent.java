package com.ledgerflow.common.event;

import java.time.Instant;
import java.util.Map;

/** Published by the Validation Service to {@link EventTopics#REJECTED} when a raw payload fails validation. */
public record TransactionRejectedEvent(
        String transactionId,
        Instant rejectedAt,
        int schemaVersion,
        String reasonCode,
        String reasonMessage,
        Map<String, Object> rawPayload
) {
    public static TransactionRejectedEvent of(
            String transactionId, String reasonCode, String reasonMessage, Map<String, Object> rawPayload
    ) {
        return new TransactionRejectedEvent(
                transactionId, Instant.now(), SchemaVersions.CURRENT, reasonCode, reasonMessage, rawPayload
        );
    }
}
