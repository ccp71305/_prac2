package com.inttra.mercury.cloudsdk.paramstore.factory;

import com.inttra.mercury.cloudsdk.paramstore.config.AwsParameterStoreConfig;
import com.inttra.mercury.cloudsdk.paramstore.api.ParameterStore;
import com.inttra.mercury.cloudsdk.paramstore.impl.SsmParameterStore;
import com.inttra.mercury.cloudsdk.paramstore.transform.impl.SsmParameterTransformation;
import software.amazon.awssdk.services.ssm.SsmClient;

import java.util.List;

public class ParameterStoreClientFactory {
    public static ParameterStore createParameterStore(AwsParameterStoreConfig config) {
        SsmClient ssmClient = SsmClient.builder()
            .region(config.getRegion().getRegionDelegate())
            .endpointOverride(config.getEndpointOverride())
            .credentialsProvider(config.getCredentialsProvider().getCredentialProviderDelegate())
            .overrideConfiguration(b -> b
                .apiCallTimeout(config.getClientExecutionTimeout()))
            .build();
        
        return new SsmParameterStore(ssmClient, List.of(new SsmParameterTransformation()));
    }
}
