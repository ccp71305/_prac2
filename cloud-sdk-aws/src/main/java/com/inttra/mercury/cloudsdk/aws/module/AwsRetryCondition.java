package com.inttra.mercury.cloudsdk.aws.module;

import com.amazonaws.AmazonClientException;
import com.amazonaws.AmazonWebServiceRequest;
import com.amazonaws.retry.RetryPolicy;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class AwsRetryCondition implements RetryPolicy.RetryCondition {
    @Override
    public boolean shouldRetry(AmazonWebServiceRequest amazonWebServiceRequest, AmazonClientException e, int i) {
        log.warn(String.format("Failed calling %s, attempt #%s", amazonWebServiceRequest, i), e.getMessage());
        return true;
    }
}
