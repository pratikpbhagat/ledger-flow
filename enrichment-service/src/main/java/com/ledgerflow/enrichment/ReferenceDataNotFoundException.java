package com.ledgerflow.enrichment;

/**
 * Thrown when a required piece of reference data (account, FX rate) can't be resolved. Left
 * unhandled so the SQS message becomes visible again and is retried up to the queue's redrive
 * policy before landing in the DLQ - a missing account/rate today may be a sync lag, not
 * necessarily permanently missing data.
 */
public class ReferenceDataNotFoundException extends RuntimeException {

    public ReferenceDataNotFoundException(String message) {
        super(message);
    }
}
