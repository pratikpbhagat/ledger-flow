package com.ledgerflow.common.event;

/** SNS topic names shared by every service. Must match the topics provisioned in scripts/localstack-init.sh / Terraform. */
public final class EventTopics {

    public static final String RAW = "transactions-raw";
    public static final String VALID = "transactions-valid";
    public static final String REJECTED = "transactions-rejected";

    /** FIFO: feeds {@link QueueNames#RECONCILIATION_SUB}, which needs per-account ordering. */
    public static final String ENRICHED = "transactions-enriched.fifo";
    public static final String RECONCILED = "transactions-reconciled";

    private EventTopics() {
    }
}
