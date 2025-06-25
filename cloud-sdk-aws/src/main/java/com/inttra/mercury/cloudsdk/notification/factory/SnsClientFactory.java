package com.inttra.mercury.cloudsdk.notification.factory;

import com.inttra.mercury.cloudsdk.notification.impl.SnsService;
import software.amazon.awssdk.regions.Region;

public class SnsClientFactory {
    public static com.inttra.mercury.cloudsdk.notification.api.NotificationService createSnsClient(com.inttra.mercury.cloudsdk.notification.config.NotificationClientConfig config) {
        software.amazon.awssdk.services.sns.SnsClient snsClient = software.amazon.awssdk.services.sns.SnsClient.builder()
            .region(config.getRegion())
            .endpointOverride(config.getEndpointOverride())
            .credentialsProvider(config.getCredentialsProvider())
            .overrideConfiguration(b -> b
                .apiCallTimeout(config.getClientExecutionTimeout()))
            .build();
        
        return new SnsService(snsClient);
    }
    
    private static final software.amazon.awssdk.regions.Region DEFAULT_REGION = software.amazon.awssdk.regions.Region.US_EAST_1;
    
    public static software.amazon.awssdk.services.sns.SnsClient createSnsClient() {
        return createSnsClient(DEFAULT_REGION);
    }
    
    public static software.amazon.awssdk.services.sns.SnsClient createSnsClient(Region region) {
        return software.amazon.awssdk.services.sns.SnsClient.builder()
            .region(region)
            .build();
    }
}

