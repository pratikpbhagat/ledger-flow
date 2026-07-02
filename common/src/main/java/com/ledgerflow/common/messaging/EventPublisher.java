package com.ledgerflow.common.messaging;

import io.awspring.cloud.sns.core.SnsHeaders;
import io.awspring.cloud.sns.core.SnsTemplate;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Thin wrapper around {@link SnsTemplate} so services publish events without touching the AWS SDK directly. */
@Component
public class EventPublisher {

    private final SnsTemplate snsTemplate;

    public EventPublisher(SnsTemplate snsTemplate) {
        this.snsTemplate = snsTemplate;
    }

    public void publish(String topicName, Object event) {
        snsTemplate.convertAndSend(topicName, event);
    }

    /** For FIFO topics: {@code messageGroupId} preserves ordering within the group (e.g. per account),
     * {@code deduplicationId} suppresses SNS-level re-publishes of the same logical event. */
    public void publishOrdered(String topicName, Object event, String messageGroupId, String deduplicationId) {
        snsTemplate.convertAndSend(topicName, event, Map.of(
                SnsHeaders.MESSAGE_GROUP_ID_HEADER, messageGroupId,
                SnsHeaders.MESSAGE_DEDUPLICATION_ID_HEADER, deduplicationId
        ));
    }
}
