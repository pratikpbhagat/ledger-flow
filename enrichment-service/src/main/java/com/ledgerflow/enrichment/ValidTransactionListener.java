package com.ledgerflow.enrichment;

import com.ledgerflow.common.event.EventTopics;
import com.ledgerflow.common.event.QueueNames;
import com.ledgerflow.common.event.TransactionEnrichedEvent;
import com.ledgerflow.common.event.TransactionValidEvent;
import com.ledgerflow.common.messaging.EventPublisher;
import io.awspring.cloud.sqs.annotation.SqsListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ValidTransactionListener {

    private static final Logger log = LoggerFactory.getLogger(ValidTransactionListener.class);

    private final EnrichmentService enrichmentService;
    private final EventPublisher eventPublisher;

    public ValidTransactionListener(EnrichmentService enrichmentService, EventPublisher eventPublisher) {
        this.enrichmentService = enrichmentService;
        this.eventPublisher = eventPublisher;
    }

    @SqsListener(QueueNames.ENRICHMENT_SUB)
    public void onMessage(TransactionValidEvent event) {
        TransactionEnrichedEvent enriched = enrichmentService.enrich(event);
        // transactions-enriched is FIFO: group by account so Reconciliation sees each account's
        // transactions in order, and dedup by transaction_id as a first line of defense against
        // SNS-level re-publishes on redelivery.
        eventPublisher.publishOrdered(
                EventTopics.ENRICHED, enriched, String.valueOf(enriched.accountId()), enriched.transactionId());
        log.info("Transaction {} enriched (amountUsd={})", event.transactionId(), enriched.amountUsd());
    }
}
