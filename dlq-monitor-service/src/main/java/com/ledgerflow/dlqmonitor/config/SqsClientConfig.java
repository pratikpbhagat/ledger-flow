package com.ledgerflow.dlqmonitor.config;

import java.net.URI;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;

/**
 * spring-cloud-aws-starter-sqs only auto-configures the async SqsAsyncClient (for
 * SqsTemplate/@SqsListener use); DlqMonitorService needs the synchronous SqsClient directly,
 * so it's wired here from the same spring.cloud.aws.* properties.
 */
@Configuration
public class SqsClientConfig {

    @Bean
    public SqsClient sqsClient(
            @Value("${spring.cloud.aws.region.static}") String region,
            @Value("${spring.cloud.aws.credentials.access-key}") String accessKey,
            @Value("${spring.cloud.aws.credentials.secret-key}") String secretKey,
            @Value("${spring.cloud.aws.sqs.endpoint}") String endpoint) {
        return SqsClient.builder()
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)))
                .endpointOverride(URI.create(endpoint))
                .build();
    }
}
