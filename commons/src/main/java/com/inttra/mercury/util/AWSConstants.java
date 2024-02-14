package com.inttra.mercury.util;

import com.amazonaws.ClientConfiguration;
import com.amazonaws.retry.PredefinedBackoffStrategies;
import com.amazonaws.retry.RetryPolicy;
import com.inttra.mercury.messaging.config.AwsRetryCondition;

public class AWSConstants {

    public final static RetryPolicy STANDARD_RETURN_POLICY = new RetryPolicy(
            new AwsRetryCondition(),
            new PredefinedBackoffStrategies.ExponentialBackoffStrategy(500, 5000),
            3,
            false);

    public final static ClientConfiguration STANDARD_SQS_READER_CONFIGURATION = new ClientConfiguration()
            .withMaxErrorRetry(3)
            .withRetryPolicy(STANDARD_RETURN_POLICY)
            .withConnectionTimeout(1000)
            .withMaxConnections(50);

    public final static ClientConfiguration STANDARD_SQS_WRITER_CONFIGURATION = new ClientConfiguration()
            .withMaxErrorRetry(3)
            .withRetryPolicy(STANDARD_RETURN_POLICY)
            .withConnectionTimeout(1000)
            .withClientExecutionTimeout(10000)
            .withSocketTimeout(5000) //read timeout
            .withMaxConnections(50);

    public final static ClientConfiguration STANDARD_SNS_PUBLISH_CONFIGURATION = new ClientConfiguration()
            .withMaxErrorRetry(2)
            .withRetryPolicy(STANDARD_RETURN_POLICY)
            .withConnectionTimeout(1000)
            .withClientExecutionTimeout(10000)
            .withSocketTimeout(5000) //read timeout
            .withMaxConnections(50);
}
