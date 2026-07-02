package com.ledgerflow.validation;

import com.ledgerflow.common.event.EventTopics;
import com.ledgerflow.common.event.QueueNames;
import com.ledgerflow.common.event.TransactionRawEvent;
import com.ledgerflow.common.messaging.EventPublisher;
import io.awspring.cloud.sqs.annotation.SqsListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class RawTransactionListener {

    private static final Logger log = LoggerFactory.getLogger(RawTransactionListener.class);

    private final TransactionValidator validator;
    private final EventPublisher eventPublisher;

    public RawTransactionListener(TransactionValidator validator, EventPublisher eventPublisher) {
        this.validator = validator;
        this.eventPublisher = eventPublisher;
    }

    @SqsListener(QueueNames.VALIDATION_SUB)
    public void onMessage(TransactionRawEvent event) {
        ValidationResult result = validator.validate(event);
        switch (result) {
            case ValidationResult.Valid valid -> {
                eventPublisher.publish(EventTopics.VALID, valid.event());
                log.info("Transaction {} passed validation", event.transactionId());
            }
            case ValidationResult.Rejected rejected -> {
                eventPublisher.publish(EventTopics.REJECTED, rejected.event());
                log.info("Transaction {} rejected: {}", event.transactionId(), rejected.event().reasonCode());
            }
        }
    }
}
