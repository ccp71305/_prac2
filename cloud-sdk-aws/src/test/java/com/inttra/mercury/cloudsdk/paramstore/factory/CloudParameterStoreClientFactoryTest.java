package com.inttra.mercury.cloudsdk.paramstore.factory;

import com.inttra.mercury.cloudsdk.aws.config.AwsRegionWrapper;
import com.inttra.mercury.cloudsdk.paramstore.api.CloudParameterStore;
import com.inttra.mercury.cloudsdk.paramstore.config.AwsParameterStoreConfig;
import com.inttra.mercury.cloudsdk.paramstore.impl.SsmCloudParameterStore;
import com.inttra.mercury.cloudsdk.paramstore.transform.impl.SsmParameterTransformation;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.regions.Region;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class CloudParameterStoreClientFactoryTest {
    
    static Stream<AwsParameterStoreConfig> configProvider() {
        AwsParameterStoreConfig config1 = mock(AwsParameterStoreConfig.class);
        var regionWrapper1 = mock(AwsRegionWrapper.class);
        when(regionWrapper1.getRegionDelegate()).thenReturn(Region.US_EAST_1);
        when(config1.getRegion()).thenReturn(regionWrapper1);
        when(config1.getRegion().getRegionDelegate()).thenReturn(Region.US_EAST_1);
        when(config1.getEndpointOverride()).thenReturn(URI.create("http://localhost:4566"));
        var credsProvider1 = mock(com.inttra.mercury.cloudsdk.aws.config.AwsCredentialsProviderWrapper.class);
        when(credsProvider1.getCredentialProviderDelegate()).thenReturn(mock(AwsCredentialsProvider.class));
        when(config1.getCredentialsProvider()).thenReturn(credsProvider1);
        when(config1.getClientExecutionTimeout()).thenReturn(Duration.ofSeconds(10));
        
        AwsParameterStoreConfig config2 = mock(AwsParameterStoreConfig.class);
        var regionWrapper2 = mock(AwsRegionWrapper.class);
        when(regionWrapper2.getRegionDelegate()).thenReturn(Region.EU_WEST_1);
        when(config2.getRegion()).thenReturn(regionWrapper2);
        when(config2.getEndpointOverride()).thenReturn(URI.create("https://ssm.eu-west-1.amazonaws.com"));
        var credsProvider2 = mock(com.inttra.mercury.cloudsdk.aws.config.AwsCredentialsProviderWrapper.class);
        when(credsProvider2.getCredentialProviderDelegate()).thenReturn(mock(AwsCredentialsProvider.class));
        when(config2.getCredentialsProvider()).thenReturn(credsProvider2);
        when(config2.getClientExecutionTimeout()).thenReturn(Duration.ofSeconds(30));
        
        return Stream.of(config1, config2);
    }
    
    @ParameterizedTest
    @MethodSource("configProvider")
    void createParameterStore_returnsSsmParameterStore(AwsParameterStoreConfig config) throws NoSuchFieldException, IllegalAccessException{
        CloudParameterStore store = ParameterStoreClientFactory.createParameterStore(config);
        
        assertThat(store).isInstanceOf(SsmCloudParameterStore.class);
        
        SsmCloudParameterStore ssmStore = (SsmCloudParameterStore) store;
        
        // Check that the transformations list contains SsmParameterTransformation
        var field = SsmCloudParameterStore.class.getDeclaredField("transformations");
        field.setAccessible(true);
        List<?> transformations = (List<?>) field.get(ssmStore);
        assertThat(transformations).hasSize(1);
        assertThat(transformations.get(0)).isInstanceOf(SsmParameterTransformation.class);
        
        // Check that the ssmClient field is not null
        var ssmClientField = SsmCloudParameterStore.class.getDeclaredField("ssmClient");
        ssmClientField.setAccessible(true);
        Object ssmClient = ssmClientField.get(ssmStore);
        assertThat(ssmClient).isNotNull();
    }
}