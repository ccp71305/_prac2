package com.inttra.mercury.cloudsdk.paramstore.factory;

import com.inttra.mercury.cloudsdk.paramstore.config.AwsParameterStoreConfig;
import com.inttra.mercury.cloudsdk.paramstore.api.ParameterStore;
import com.inttra.mercury.cloudsdk.paramstore.impl.SsmParameterStore;
import software.amazon.awssdk.services.ssm.SsmClient;

public class ParameterStoreClientFactory {
    public static ParameterStore createParameterStore(AwsParameterStoreConfig config) {
        SsmClient ssmClient = SsmClient.builder()
            .region(config.getRegion())
            .endpointOverride(config.getEndpointOverride())
            .credentialsProvider(config.getCredentialsProvider())
            .overrideConfiguration(b -> b
                .apiCallTimeout(config.getClientExecutionTimeout()))
            .build();
        
        return new SsmParameterStore(ssmClient);
    }
}
