package com.ledgerflow.reconciliation.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "expected_ledger_entries")
public class ExpectedLedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transaction_id")
    private String transactionId;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "expected_amount", nullable = false)
    private BigDecimal expectedAmount;

    @Column(name = "expected_currency", nullable = false, columnDefinition = "char(3)")
    @JdbcTypeCode(SqlTypes.CHAR)
    private String expectedCurrency;

    @Column(nullable = false)
    private String status;

    protected ExpectedLedgerEntry() {
    }

    public Long getAccountId() {
        return accountId;
    }

    public BigDecimal getExpectedAmount() {
        return expectedAmount;
    }

    public String getExpectedCurrency() {
        return expectedCurrency;
    }

    public String getStatus() {
        return status;
    }

    public void claim(String transactionId) {
        this.transactionId = transactionId;
    }

    public void markStatus(String status) {
        this.status = status;
    }
}
