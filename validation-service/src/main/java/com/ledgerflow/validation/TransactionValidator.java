package com.ledgerflow.validation;

import com.ledgerflow.common.event.TransactionRawEvent;
import com.ledgerflow.common.event.TransactionRejectedEvent;
import com.ledgerflow.common.event.TransactionValidEvent;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.Currency;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Structural validation only: required fields, ISO currency codes, amount sanity. Stateless by
 * design - no DB lookups here, so this service scales horizontally without contention.
 */
@Component
public class TransactionValidator {

    private static final BigDecimal MAX_SANE_AMOUNT = new BigDecimal("100000000");

    public ValidationResult validate(TransactionRawEvent raw) {
        Map<String, Object> payload = raw.payload();
        if (payload == null) {
            return reject(raw, RejectionReason.MISSING_FIELD, "payload is empty");
        }

        String accountNumber = stringField(payload, "accountNumber");
        if (accountNumber == null || accountNumber.isBlank()) {
            return reject(raw, RejectionReason.MISSING_FIELD, "accountNumber is required");
        }

        String currency = stringField(payload, "currency");
        if (currency == null || !isValidCurrency(currency)) {
            return reject(raw, RejectionReason.INVALID_CURRENCY, "currency '" + currency + "' is not a valid ISO 4217 code");
        }

        BigDecimal amount = parseAmount(payload.get("amount"));
        if (amount == null) {
            return reject(raw, RejectionReason.INVALID_AMOUNT, "amount is missing or not numeric");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0 || amount.compareTo(MAX_SANE_AMOUNT) > 0) {
            return reject(raw, RejectionReason.INVALID_AMOUNT, "amount " + amount + " is out of the sane range");
        }

        Instant transactionDate = parseTransactionDate(payload.get("transactionDate"));
        if (payload.get("transactionDate") != null && transactionDate == null) {
            return reject(raw, RejectionReason.INVALID_DATE, "transactionDate could not be parsed as ISO-8601");
        }

        String counterpartyAccountNumber = stringField(payload, "counterpartyAccountNumber");

        TransactionValidEvent event = TransactionValidEvent.of(
                raw.transactionId(),
                accountNumber,
                amount,
                currency.toUpperCase(),
                counterpartyAccountNumber,
                transactionDate != null ? transactionDate : raw.ingestedAt()
        );
        return new ValidationResult.Valid(event);
    }

    private ValidationResult reject(TransactionRawEvent raw, String reasonCode, String reasonMessage) {
        TransactionRejectedEvent event = TransactionRejectedEvent.of(raw.transactionId(), reasonCode, reasonMessage, raw.payload());
        return new ValidationResult.Rejected(event);
    }

    private String stringField(Map<String, Object> payload, String key) {
        Object value = payload.get(key);
        return value != null ? String.valueOf(value) : null;
    }

    private boolean isValidCurrency(String code) {
        try {
            Currency.getInstance(code.toUpperCase());
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private BigDecimal parseAmount(Object rawAmount) {
        if (rawAmount == null) {
            return null;
        }
        try {
            return new BigDecimal(String.valueOf(rawAmount));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Instant parseTransactionDate(Object rawDate) {
        if (rawDate == null) {
            return null;
        }
        try {
            return Instant.parse(String.valueOf(rawDate));
        } catch (DateTimeException e) {
            return null;
        }
    }
}
