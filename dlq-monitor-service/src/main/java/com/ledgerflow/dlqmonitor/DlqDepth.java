package com.ledgerflow.dlqmonitor;

/** {@code depth} is null when the queue hasn't been provisioned yet, distinct from a confirmed-empty queue (0). */
public record DlqDepth(String queueName, Long depth) {
}
