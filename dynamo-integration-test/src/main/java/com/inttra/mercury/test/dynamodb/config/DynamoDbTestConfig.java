package com.inttra.mercury.test.dynamodb.config;

import lombok.Builder;
import lombok.Value;

/**
 * Configuration for DynamoDB integration tests.
 * Contains connection details for the test DynamoDB instance.
 *
 * @since 1.0.6-SNAPSHOT
 */
@Value
@Builder
public class DynamoDbTestConfig {
    
    /**
     * The endpoint URL for DynamoDB service.
     */
    String endpointUrl;
    
    /**
     * The AWS region for DynamoDB.
     */
    String region;
    
    /**
     * The AWS access key for authentication.
     */
    String accessKey;
    
    /**
     * The AWS secret key for authentication.
     */
    String secretKey;
}
