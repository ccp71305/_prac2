package com.inttra.mercury.cloudsdk.paramstore.factory;

import com.inttra.mercury.cloudsdk.paramstore.api.CloudParameterStore;
import com.inttra.mercury.cloudsdk.paramstore.config.AwsParameterStoreConfig;
import com.inttra.mercury.cloudsdk.paramstore.impl.SsmCloudParameterStore;
import com.inttra.mercury.cloudsdk.paramstore.transform.impl.SsmParameterTransformation;
import software.amazon.awssdk.services.ssm.SsmClient;

import java.util.List;

/**
 * Factory class for creating instances of {@link CloudParameterStore}.
 * Provides a method to create a parameter store client configured with AWS Systems Manager.
 */
public class ParameterStoreClientFactory {
    
    /**
     * Creates a new {@link CloudParameterStore} instance using the provided configuration.
     *
     * @param config The {@link AwsParameterStoreConfig} containing the configuration for the parameter store client.
     * @return A {@link CloudParameterStore} instance configured with the specified settings.
     */
    public static CloudParameterStore createParameterStore(AwsParameterStoreConfig config) {
        SsmClient ssmClient = SsmClient.builder()
            .region(config.getRegion().getRegionDelegate())
            .endpointOverride(config.getEndpointOverride())
            .credentialsProvider(config.getCredentialsProvider().getCredentialProviderDelegate())
            .overrideConfiguration(b -> b
                .apiCallTimeout(config.getClientExecutionTimeout()))
            .build();
        // Return a new CloudParameterStore instance with the SSM client and transformations
        return new SsmCloudParameterStore(ssmClient, List.of(new SsmParameterTransformation()));
    }
}
