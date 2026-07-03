package com.ledgerflow.reconciliation.domain;

import com.ledgerflow.common.event.ReconciliationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * System of record. {@code transaction_id} carries a unique constraint at the DB level - the
 * second line of defense for idempotency, behind the application's existence check in
 * {@code ReconciliationService.reconcile}.
 */
@Entity
@Table(name = "reconciled_transactions")
public class ReconciledTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transaction_id", nullable = false, unique = true)
    private String transactionId;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(nullable = false, columnDefinition = "char(3)")
    @JdbcTypeCode(SqlTypes.CHAR)
    private String currency;

    @Column(name = "amount_usd", nullable = false)
    private BigDecimal amountUsd;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReconciliationStatus status;

    @Column(name = "discrepancy_detail")
    private String discrepancyDetail;

    @Column(name = "reconciled_at", nullable = false)
    private Instant reconciledAt;

    protected ReconciledTransaction() {
    }

    public ReconciledTransaction(
            String transactionId,
            Long accountId,
            BigDecimal amount,
            String currency,
            BigDecimal amountUsd,
            ReconciliationStatus status,
            String discrepancyDetail
    ) {
        this.transactionId = transactionId;
        this.accountId = accountId;
        this.amount = amount;
        this.currency = currency;
        this.amountUsd = amountUsd;
        this.status = status;
        this.discrepancyDetail = discrepancyDetail;
        this.reconciledAt = Instant.now();
    }
}
