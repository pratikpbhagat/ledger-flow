package com.ledgerflow.validation;

import com.ledgerflow.common.event.TransactionRejectedEvent;
import com.ledgerflow.common.event.TransactionValidEvent;

public sealed interface ValidationResult {

    record Valid(TransactionValidEvent event) implements ValidationResult {
    }

    record Rejected(TransactionRejectedEvent event) implements ValidationResult {
    }
}
