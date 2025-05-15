package com.inttra.mercury.cloudsdk.storage.main;

import com.inttra.mercury.cloudsdk.storage.config.impl.AwsCredentialsProviderWrapper;
import com.inttra.mercury.cloudsdk.storage.config.impl.AwsRegionWrapper;
import com.inttra.mercury.cloudsdk.storage.config.AwsStorageConfig;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.StandardRetryStrategy;

// for experimenting only. do not commit 
public class ConfigMain {
    public static void main(String[] args) {
        AwsCredentialsProviderWrapper awsCredentials =
            new AwsCredentialsProviderWrapper(DefaultCredentialsProvider.create());
        
        AwsRegionWrapper awsRegion =
            new AwsRegionWrapper(Region.US_EAST_1);
        
        AwsStorageConfig awsConfig = AwsStorageConfig.builder()
            .region(awsRegion)
            .credentialsProvider(awsCredentials)
            .retryStrategy(StandardRetryStrategy.builder().build())
            .checksumValidationEnabled(true)
            .build();
        
    }
}
