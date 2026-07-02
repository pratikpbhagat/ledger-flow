package com.ledgerflow.rejection;

import com.ledgerflow.common.event.QueueNames;
import com.ledgerflow.common.event.TransactionRejectedEvent;
import com.ledgerflow.rejection.domain.RejectedTransaction;
import com.ledgerflow.rejection.repository.RejectedTransactionRepository;
import io.awspring.cloud.sqs.annotation.SqsListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Persists rejections so failure paths are auditable, not just logged and forgotten. */
@Component
public class RejectedTransactionListener {

    private static final Logger log = LoggerFactory.getLogger(RejectedTransactionListener.class);

    private final RejectedTransactionRepository repository;

    public RejectedTransactionListener(RejectedTransactionRepository repository) {
        this.repository = repository;
    }

    @SqsListener(QueueNames.REJECTED_SUB)
    @Transactional
    public void onMessage(TransactionRejectedEvent event) {
        if (repository.existsByTransactionId(event.transactionId())) {
            log.info("Transaction {} already recorded as rejected, skipping redelivery", event.transactionId());
            return;
        }

        RejectedTransaction record = new RejectedTransaction(
                event.transactionId(), event.rawPayload(), event.reasonCode(), event.reasonMessage());

        try {
            repository.saveAndFlush(record);
            log.info("Recorded rejected transaction {} ({})", event.transactionId(), event.reasonCode());
        } catch (DataIntegrityViolationException e) {
            log.info("Transaction {} hit the unique constraint on redelivery, skipping", event.transactionId());
        }
    }
}
