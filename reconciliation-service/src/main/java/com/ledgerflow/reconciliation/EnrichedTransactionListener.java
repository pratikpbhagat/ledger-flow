package com.ledgerflow.reconciliation;

import com.ledgerflow.common.event.EventTopics;
import com.ledgerflow.common.event.QueueNames;
import com.ledgerflow.common.event.TransactionEnrichedEvent;
import com.ledgerflow.common.event.TransactionReconciledEvent;
import com.ledgerflow.common.messaging.EventPublisher;
import io.awspring.cloud.sqs.annotation.SqsListener;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class EnrichedTransactionListener {

    private static final Logger log = LoggerFactory.getLogger(EnrichedTransactionListener.class);

    private final ReconciliationService reconciliationService;
    private final EventPublisher eventPublisher;

    public EnrichedTransactionListener(ReconciliationService reconciliationService, EventPublisher eventPublisher) {
        this.reconciliationService = reconciliationService;
        this.eventPublisher = eventPublisher;
    }

    @SqsListener(QueueNames.RECONCILIATION_SUB)
    public void onMessage(TransactionEnrichedEvent event) {
        Optional<TransactionReconciledEvent> reconciled = reconciliationService.reconcile(event);
        reconciled.ifPresent(r -> {
            eventPublisher.publish(EventTopics.RECONCILED, r);
            log.info("Transaction {} reconciled with status {}", event.transactionId(), r.status());
        });
    }
}
