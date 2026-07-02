package com.ledgerflow.rejection.repository;

import com.ledgerflow.rejection.domain.RejectedTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RejectedTransactionRepository extends JpaRepository<RejectedTransaction, Long> {

    boolean existsByTransactionId(String transactionId);
}
