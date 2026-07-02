package com.ledgerflow.reconciliation.repository;

import com.ledgerflow.reconciliation.domain.ReconciledTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReconciledTransactionRepository extends JpaRepository<ReconciledTransaction, Long> {

    boolean existsByTransactionId(String transactionId);
}
