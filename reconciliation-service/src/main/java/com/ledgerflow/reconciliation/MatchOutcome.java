package com.ledgerflow.reconciliation;

import com.ledgerflow.common.event.ReconciliationStatus;

record MatchOutcome(ReconciliationStatus status, String discrepancyDetail) {
}
