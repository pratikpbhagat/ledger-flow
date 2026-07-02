package com.ledgerflow.reconciliation.repository;

import com.ledgerflow.reconciliation.domain.ExpectedLedgerEntry;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExpectedLedgerEntryRepository extends JpaRepository<ExpectedLedgerEntry, Long> {

    Optional<ExpectedLedgerEntry> findByTransactionId(String transactionId);

    List<ExpectedLedgerEntry> findByAccountIdAndExpectedAmountAndExpectedCurrencyAndTransactionIdIsNull(
            Long accountId, BigDecimal expectedAmount, String expectedCurrency);
}
