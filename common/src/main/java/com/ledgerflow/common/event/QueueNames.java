package com.ledgerflow.common.event;

/**
 * SQS queue names shared by every service. Each entry here has a matching "-dlq" queue
 * provisioned alongside it (see scripts/localstack-init.sh), wired via a redrive policy.
 *
 * <p>{@code RECONCILIATION_SUB} is FIFO: reconciliation must see a given account's transactions
 * in order (matching against expected ledger entries is order-sensitive), while validation is
 * throughput-oriented and doesn't need it - hence a standard queue there. Blanket-applying FIFO
 * everywhere would trade away parallelism nothing here needs.
 */
public final class QueueNames {

    public static final String VALIDATION_SUB = "validation-sub";
    public static final String ENRICHMENT_SUB = "enrichment-sub";
    public static final String RECONCILIATION_SUB = "reconciliation-sub.fifo";
    public static final String REJECTED_SUB = "rejected-sub";

    public static final String DLQ_SUFFIX = "-dlq";
    private static final String FIFO_SUFFIX = ".fifo";

    public static String dlqOf(String queueName) {
        if (queueName.endsWith(FIFO_SUFFIX)) {
            String base = queueName.substring(0, queueName.length() - FIFO_SUFFIX.length());
            return base + DLQ_SUFFIX + FIFO_SUFFIX;
        }
        return queueName + DLQ_SUFFIX;
    }

    private QueueNames() {
    }
}
