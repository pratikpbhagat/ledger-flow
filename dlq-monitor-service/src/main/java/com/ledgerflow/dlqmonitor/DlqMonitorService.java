package com.ledgerflow.dlqmonitor;

import com.ledgerflow.common.event.QueueNames;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.GetQueueAttributesRequest;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlRequest;
import software.amazon.awssdk.services.sqs.model.QueueAttributeName;
import software.amazon.awssdk.services.sqs.model.QueueDoesNotExistException;

@Service
public class DlqMonitorService {

    private static final Logger log = LoggerFactory.getLogger(DlqMonitorService.class);

    private static final List<String> MONITORED_QUEUES = List.of(
            QueueNames.VALIDATION_SUB,
            QueueNames.ENRICHMENT_SUB,
            QueueNames.RECONCILIATION_SUB,
            QueueNames.REJECTED_SUB
    );

    private final SqsClient sqsClient;

    public DlqMonitorService(SqsClient sqsClient) {
        this.sqsClient = sqsClient;
    }

    public List<DlqDepth> currentDepths() {
        return MONITORED_QUEUES.stream()
                .map(QueueNames::dlqOf)
                .map(dlqName -> new DlqDepth(dlqName, depthOf(dlqName)))
                .toList();
    }

    private Long depthOf(String queueName) {
        try {
            String queueUrl = sqsClient.getQueueUrl(GetQueueUrlRequest.builder().queueName(queueName).build()).queueUrl();
            var attributes = sqsClient.getQueueAttributes(GetQueueAttributesRequest.builder()
                    .queueUrl(queueUrl)
                    .attributeNames(QueueAttributeName.APPROXIMATE_NUMBER_OF_MESSAGES)
                    .build());
            return Long.valueOf(attributes.attributes().get(QueueAttributeName.APPROXIMATE_NUMBER_OF_MESSAGES));
        } catch (QueueDoesNotExistException e) {
            log.warn("DLQ {} has not been provisioned yet", queueName);
            return null;
        }
    }
}
