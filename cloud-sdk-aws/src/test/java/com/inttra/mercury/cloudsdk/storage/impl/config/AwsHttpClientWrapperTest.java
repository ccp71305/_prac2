package com.inttra.mercury.cloudsdk.storage.impl.config;

import com.inttra.mercury.cloudsdk.storage.config.impl.AwsHttpClientWrapper;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.http.async.SdkAsyncHttpClient;
import software.amazon.awssdk.http.crt.AwsCrtAsyncHttpClient;

import java.time.Duration;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AwsHttpClientWrapperTest {
    
    @Nested
    class FactoryMethodsTests {
        
        @Test
        void shouldCreateWrapperWithSyncClient() {
            SdkHttpClient syncClient = ApacheHttpClient.builder()
                .connectionTimeout(Duration.ofSeconds(5))
                .build();
            
            AwsHttpClientWrapper wrapper = AwsHttpClientWrapper.ofSync(syncClient);
            
            assertThat(wrapper)
                .extracting(
                    AwsHttpClientWrapper::isAsync,
                    AwsHttpClientWrapper::getUnderlyingClient,
                    AwsHttpClientWrapper::<SdkHttpClient>getTypedClient
                )
                .containsExactly(false, syncClient, syncClient);
        }
        
        @Test
        void shouldCreateWrapperWithAsyncClient() {
            SdkAsyncHttpClient asyncClient = AwsCrtAsyncHttpClient.builder()
                .connectionTimeout(Duration.ofSeconds(5))
                .build();
            
            AwsHttpClientWrapper wrapper = AwsHttpClientWrapper.ofAsync(asyncClient);
            
            assertThat(wrapper)
                .extracting(
                    AwsHttpClientWrapper::isAsync,
                    AwsHttpClientWrapper::getUnderlyingClient,
                    AwsHttpClientWrapper::<SdkAsyncHttpClient>getTypedClient
                )
                .containsExactly(true, asyncClient, asyncClient);
        }
        
        @Test
        void shouldThrowExceptionForNullSyncClient() {
            assertThatThrownBy(() -> AwsHttpClientWrapper.ofSync(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Sync HTTP client must not be null");
        }
        
        @Test
        void shouldThrowExceptionForNullAsyncClient() {
            assertThatThrownBy(() -> AwsHttpClientWrapper.ofAsync(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Async HTTP client must not be null");
        }
    }
    
    @Nested
    class TypeSafetyTests {
        
        private static Stream<Arguments> invalidClientTypes() {
            return Stream.of(
                Arguments.of(new Object(), "Invalid object"),
                Arguments.of("string", "String"),
                Arguments.of(123, "Integer"),
                Arguments.of(new Exception(), "Exception")
            );
        }
        
        @ParameterizedTest(name = "Should throw exception for invalid client type: {1}")
        @MethodSource("invalidClientTypes")
        void shouldThrowExceptionForInvalidClientType(Object invalidClient, String description) {
            assertThatThrownBy(() -> AwsHttpClientWrapper.ofSync(invalidClient))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Client must be either SdkHttpClient or SdkAsyncHttpClient");
        }
    }
    
    @Nested
    class TypeCastingTests {
        
        @Test
        void shouldReturnCorrectTypeForSyncClient() {
            SdkHttpClient syncClient = ApacheHttpClient.builder()
                .connectionTimeout(Duration.ofSeconds(5))
                .build();
            AwsHttpClientWrapper wrapper = AwsHttpClientWrapper.ofSync(syncClient);
            
            SdkHttpClient typedClient = wrapper.getTypedClient();
            
            assertThat(typedClient)
                .isNotNull()
                .isEqualTo(syncClient)
                .isInstanceOf(ApacheHttpClient.class);
        }
        
        @Test
        void shouldReturnCorrectTypeForAsyncClient() {
            SdkAsyncHttpClient asyncClient = AwsCrtAsyncHttpClient.builder()
                .connectionTimeout(Duration.ofSeconds(5))
                .build();
            AwsHttpClientWrapper wrapper = AwsHttpClientWrapper.ofAsync(asyncClient);
            
            SdkAsyncHttpClient typedClient = wrapper.getTypedClient();
            
            assertThat(typedClient)
                .isNotNull()
                .isEqualTo(asyncClient)
                .isInstanceOf(AwsCrtAsyncHttpClient.class);
        }
        
        @Test
        void shouldThrowClassCastExceptionForIncorrectType() {
            SdkHttpClient syncClient = ApacheHttpClient.builder()
                .connectionTimeout(Duration.ofSeconds(5))
                .build();
            AwsHttpClientWrapper wrapper = AwsHttpClientWrapper.ofSync(syncClient);
            
            assertThatThrownBy(() -> {
                SdkAsyncHttpClient wrongType = wrapper.getTypedClient();
            }).isInstanceOf(ClassCastException.class);
        }
    }
    
    @Nested
    class ClientStateTests {
        
        @ParameterizedTest(name = "isAsync should return {0} for {1} client")
        @MethodSource("clientTypes")
        void shouldReturnCorrectAsyncState(boolean expectedIsAsync, Object client) {
            AwsHttpClientWrapper wrapper = expectedIsAsync ?
                AwsHttpClientWrapper.ofAsync((SdkAsyncHttpClient) client) :
                AwsHttpClientWrapper.ofSync((SdkHttpClient) client);
            
            assertThat(wrapper.isAsync()).isEqualTo(expectedIsAsync);
        }
        
        private static Stream<Arguments> clientTypes() {
            return Stream.of(
                Arguments.of(false, ApacheHttpClient.builder()
                    .connectionTimeout(Duration.ofSeconds(5))
                    .build()),
                Arguments.of(true, AwsCrtAsyncHttpClient.builder()
                    .connectionTimeout(Duration.ofSeconds(5))
                    .build())
            );
        }
    }
}
