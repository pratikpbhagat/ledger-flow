package com.ledgerflow.ingestion;

import com.ledgerflow.common.event.EventTopics;
import com.ledgerflow.common.event.TransactionRawEvent;
import com.ledgerflow.common.messaging.EventPublisher;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Entry point into the pipeline. Deliberately does no structural validation - it only assigns
 * a transaction_id when the caller didn't supply one, and hands the payload off as-is. The
 * Validation Service is where "is this well-formed" is decided.
 */
@RestController
public class TransactionController {

    private static final Logger log = LoggerFactory.getLogger(TransactionController.class);
    private static final String TRANSACTION_ID_KEY = "transactionId";

    private final EventPublisher eventPublisher;

    public TransactionController(EventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @PostMapping("/transactions")
    public ResponseEntity<Map<String, String>> ingest(@RequestBody Map<String, Object> payload) {
        Map<String, Object> body = new HashMap<>(payload);
        String transactionId = extractOrAssignTransactionId(body);

        TransactionRawEvent event = TransactionRawEvent.of(transactionId, body);
        eventPublisher.publish(EventTopics.RAW, event);

        log.info("Ingested transaction {}", transactionId);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.of(TRANSACTION_ID_KEY, transactionId));
    }

    private String extractOrAssignTransactionId(Map<String, Object> body) {
        Object existing = body.get(TRANSACTION_ID_KEY);
        if (existing instanceof String s && !s.isBlank()) {
            return s;
        }
        String generated = UUID.randomUUID().toString();
        body.put(TRANSACTION_ID_KEY, generated);
        return generated;
    }
}
