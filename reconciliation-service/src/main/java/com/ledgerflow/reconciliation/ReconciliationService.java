package com.ledgerflow.reconciliation;

import com.ledgerflow.common.event.ReconciliationStatus;
import com.ledgerflow.common.event.TransactionEnrichedEvent;
import com.ledgerflow.common.event.TransactionReconciledEvent;
import com.ledgerflow.reconciliation.domain.ExpectedLedgerEntry;
import com.ledgerflow.reconciliation.domain.ReconciledTransaction;
import com.ledgerflow.reconciliation.repository.ExpectedLedgerEntryRepository;
import com.ledgerflow.reconciliation.repository.ReconciledTransactionRepository;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Idempotency is enforced twice: the existence check below (first line of defense) and the
 * unique constraint on reconciled_transactions.transaction_id (second line of defense, catching
 * the race where two redelivered copies of the same message pass the check concurrently).
 */
@Service
public class ReconciliationService {

    private static final Logger log = LoggerFactory.getLogger(ReconciliationService.class);

    private final ExpectedLedgerEntryRepository expectedLedgerEntryRepository;
    private final ReconciledTransactionRepository reconciledTransactionRepository;

    public ReconciliationService(
            ExpectedLedgerEntryRepository expectedLedgerEntryRepository,
            ReconciledTransactionRepository reconciledTransactionRepository
    ) {
        this.expectedLedgerEntryRepository = expectedLedgerEntryRepository;
        this.reconciledTransactionRepository = reconciledTransactionRepository;
    }

    @Transactional
    public Optional<TransactionReconciledEvent> reconcile(TransactionEnrichedEvent event) {
        if (reconciledTransactionRepository.existsByTransactionId(event.transactionId())) {
            log.info("Transaction {} already reconciled, skipping redelivery", event.transactionId());
            return Optional.empty();
        }

        MatchOutcome outcome = match(event);

        ReconciledTransaction record = new ReconciledTransaction(
                event.transactionId(),
                event.accountId(),
                event.amount(),
                event.currency(),
                event.amountUsd(),
                outcome.status(),
                outcome.discrepancyDetail()
        );

        try {
            reconciledTransactionRepository.saveAndFlush(record);
        } catch (DataIntegrityViolationException e) {
            log.info("Transaction {} hit the unique constraint on redelivery, skipping", event.transactionId());
            return Optional.empty();
        }

        return Optional.of(TransactionReconciledEvent.of(
                event.transactionId(), outcome.status(), outcome.discrepancyDetail(), event.amountUsd()));
    }

    private MatchOutcome match(TransactionEnrichedEvent event) {
        Optional<ExpectedLedgerEntry> linked = expectedLedgerEntryRepository.findByTransactionId(event.transactionId());
        if (linked.isPresent()) {
            return compare(linked.get(), event);
        }

        List<ExpectedLedgerEntry> candidates = expectedLedgerEntryRepository
                .findByAccountIdAndExpectedAmountAndExpectedCurrencyAndTransactionIdIsNull(
                        event.accountId(), event.amount(), event.currency());

        if (candidates.size() == 1) {
            ExpectedLedgerEntry entry = candidates.get(0);
            entry.claim(event.transactionId());
            entry.markStatus(ReconciliationStatus.MATCHED.name());
            return new MatchOutcome(ReconciliationStatus.MATCHED, null);
        }
        if (candidates.size() > 1) {
            return new MatchOutcome(ReconciliationStatus.DISCREPANCY,
                    "Ambiguous match: " + candidates.size() + " unclaimed expected ledger entries fit accountId="
                            + event.accountId() + " amount=" + event.amount() + " " + event.currency());
        }
        return new MatchOutcome(ReconciliationStatus.UNMATCHED,
                "No expected ledger entry for accountId=" + event.accountId()
                        + " amount=" + event.amount() + " " + event.currency());
    }

    private MatchOutcome compare(ExpectedLedgerEntry entry, TransactionEnrichedEvent event) {
        boolean accountMatches = entry.getAccountId().equals(event.accountId());
        boolean amountMatches = entry.getExpectedAmount().compareTo(event.amount()) == 0;
        boolean currencyMatches = entry.getExpectedCurrency().equalsIgnoreCase(event.currency());

        if (accountMatches && amountMatches && currencyMatches) {
            entry.markStatus(ReconciliationStatus.MATCHED.name());
            return new MatchOutcome(ReconciliationStatus.MATCHED, null);
        }

        entry.markStatus(ReconciliationStatus.DISCREPANCY.name());
        StringBuilder detail = new StringBuilder("Discrepancy against expected ledger entry:");
        if (!accountMatches) {
            detail.append(" accountId expected=").append(entry.getAccountId()).append(" actual=").append(event.accountId());
        }
        if (!amountMatches) {
            detail.append(" amount expected=").append(entry.getExpectedAmount()).append(" actual=").append(event.amount());
        }
        if (!currencyMatches) {
            detail.append(" currency expected=").append(entry.getExpectedCurrency()).append(" actual=").append(event.currency());
        }
        return new MatchOutcome(ReconciliationStatus.DISCREPANCY, detail.toString());
    }
}
