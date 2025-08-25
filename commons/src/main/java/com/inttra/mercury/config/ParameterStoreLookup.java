package com.inttra.mercury.config;

import com.inttra.mercury.cloudsdk.aws.config.AwsCredentialsProviderWrapper;
import com.inttra.mercury.cloudsdk.aws.config.AwsRegionWrapper;
import com.inttra.mercury.cloudsdk.paramstore.api.CloudParameter;
import com.inttra.mercury.cloudsdk.paramstore.api.CloudParameterStore;
import com.inttra.mercury.cloudsdk.paramstore.config.AwsParameterStoreConfig;
import com.inttra.mercury.cloudsdk.paramstore.factory.ParameterStoreClientFactory;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.text.lookup.StringLookup;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;

/**
 * Lookup implementation for retrieving values from AWS Parameter Store.
 * * @see CloudParameterStore
 * @see ParameterStoreClientFactory
 * @since 2.0.0
 */
@Slf4j
public class ParameterStoreLookup implements StringLookup {
    
    private static final AwsCredentialsProviderWrapper DEFAULT_CREDENTIALS = AwsCredentialsProviderWrapper.of(DefaultCredentialsProvider.create());
        
    private static final AwsRegionWrapper DEFAULT_REGION = new AwsRegionWrapper(Region.US_EAST_1);
    
    private final CloudParameterStore parameterStore;
    
    /**
     * Creates a lookup with default parameter store configuration.
     */
    public ParameterStoreLookup() {
        this.parameterStore = ParameterStoreClientFactory
        .createParameterStore(
            AwsParameterStoreConfig.builder()
            .region(DEFAULT_REGION)
            .credentialsProvider(DEFAULT_CREDENTIALS)
                .build());
    }
    
    /**
     * Creates a lookup with a specific parameter store implementation.
     *
     * @param parameterStore the parameter store to use for lookups
     * @throws IllegalArgumentException if parameterStore is null
     */
    public ParameterStoreLookup(CloudParameterStore parameterStore) {
        if (parameterStore == null) {
            throw new IllegalArgumentException("Parameter store must not be null");
        }
        this.parameterStore = parameterStore;
    }
    
    /**
     * Looks up a parameter value from the parameter store.
     *
     * @param parameterName name of the parameter to look up
     * @return the parameter value if found
     * @throws IllegalArgumentException if parameterName is blank
     * @throws RuntimeException if parameter lookup fails
     */
    @Override
    public String lookup(String parameterName) {
        if (StringUtils.isBlank(parameterName)) {
            throw new IllegalArgumentException("Parameter name cannot be blank");
        }
        
        return parameterStore.getParameter(parameterName)
            .map(CloudParameter::getValue)
            .orElseThrow(() -> new RuntimeException(
                String.format("No value found for parameter: %s", parameterName)));
    }
}