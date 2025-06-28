package com.inttra.mercury.cloudsdk.aws.retry;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.retry.RetryPolicyContext;
import software.amazon.awssdk.core.retry.conditions.RetryCondition;

/**
 * Always retries on failure and logs the attempt.
 * 
 * NB : Refactored for AWS SDK 2.x from com.inttra.mercury.messaging.config.AwsRetryCondition
 *
 * @see RetryCondition
 * @since 2.0.0
 */
public class AwsRetryCondition implements RetryCondition {
    
    private static final Logger log = LoggerFactory.getLogger(AwsRetryCondition.class);
    
    /**
     * Determines whether a request should be retried.
     *
     * @param context the retry policy context containing request, exception, and attempt count
     * @return true to always retry
     */
    @Override
    public boolean shouldRetry(RetryPolicyContext context) {
        SdkException exception = context.exception();
        int attempt = context.retriesAttempted();
        log.warn("Failed calling {}, attempt #{}", context.request(), attempt, exception);
        return true;
    }
}
