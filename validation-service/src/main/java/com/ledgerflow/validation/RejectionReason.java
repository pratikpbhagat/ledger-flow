package com.ledgerflow.validation;

/** Distinguishes permanent failures (this payload will never validate, so it goes straight to
 * the rejected topic rather than being retried) from the structural checks that produce them. */
public final class RejectionReason {

    public static final String MISSING_FIELD = "MISSING_FIELD";
    public static final String INVALID_CURRENCY = "INVALID_CURRENCY";
    public static final String INVALID_AMOUNT = "INVALID_AMOUNT";
    public static final String INVALID_DATE = "INVALID_DATE";

    private RejectionReason() {
    }
}
