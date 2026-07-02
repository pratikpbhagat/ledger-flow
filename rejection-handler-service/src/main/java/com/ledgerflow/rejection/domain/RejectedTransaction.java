package com.ledgerflow.rejection.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "rejected_transactions")
public class RejectedTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transaction_id", nullable = false, unique = true)
    private String transactionId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_payload", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> rawPayload;

    @Column(name = "reason_code", nullable = false)
    private String reasonCode;

    @Column(name = "reason_message")
    private String reasonMessage;

    @Column(name = "rejected_at", nullable = false)
    private Instant rejectedAt;

    protected RejectedTransaction() {
    }

    public RejectedTransaction(
            String transactionId, Map<String, Object> rawPayload, String reasonCode, String reasonMessage
    ) {
        this.transactionId = transactionId;
        this.rawPayload = rawPayload;
        this.reasonCode = reasonCode;
        this.reasonMessage = reasonMessage;
        this.rejectedAt = Instant.now();
    }
}
