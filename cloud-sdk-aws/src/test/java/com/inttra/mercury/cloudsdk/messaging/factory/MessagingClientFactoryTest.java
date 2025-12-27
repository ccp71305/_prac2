package com.inttra.mercury.cloudsdk.messaging.factory;

import com.inttra.mercury.cloudsdk.aws.config.AwsCredentialsProviderWrapper;
import com.inttra.mercury.cloudsdk.aws.config.AwsRegionWrapper;
import com.inttra.mercury.cloudsdk.messaging.api.MessagingClient;
import com.inttra.mercury.cloudsdk.messaging.aws.impl.SqsMessagingClient;
import com.inttra.mercury.cloudsdk.messaging.aws.impl.SqsMessagingClient.MessageConverter;
import com.inttra.mercury.cloudsdk.messaging.config.AwsMessagingClientConfig;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.mockito.Mockito;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import java.lang.reflect.Field;

class MessagingClientFactoryTest {
    
    private static final String VALID_QUEUE_URL = "https://sqs.us-east-1.amazonaws.com/123456789012/my-queue";
    private static final String VALID_S3_BUCKET = "my-bucket";
    private static final AwsRegionWrapper VALID_REGION = AwsRegionWrapper.of(Region.US_EAST_1.id());
    private static final AwsCredentialsProviderWrapper VALID_CREDS = AwsCredentialsProviderWrapper.of(DefaultCredentialsProvider.create());
    
    // pass through converter
    private static final MessageConverter<String> STRING_CONVERTER =
        new MessageConverter<String>() {
            @Override
            public String toString(String value) { return value; }
            @Override
            public String fromString(String message) { return message; }
        };
    
    private static AwsMessagingClientConfig.Builder baseConfigBuilder() {
        return AwsMessagingClientConfig.builder()
            .region(VALID_REGION)
            .credentialsProvider(VALID_CREDS)
            .queueUrl(VALID_QUEUE_URL)
            .maxMessages(10)
            .maxConnections(10);
    }
    
    @Nested
    class CreateConfiguredClientTests {
        
        @Test
        void shouldCreateConfiguredClientWithValidConfig() {
            // Arrange
            AwsMessagingClientConfig config = baseConfigBuilder().build();
            
            // Act
            MessagingClient<String> client = MessagingClientFactory.createConfiguredClient(config, STRING_CONVERTER);
            
            // Assert
            assertThat(client).isInstanceOf(SqsMessagingClient.class);
        }
        
        @Test
        void shouldThrowIfConfigIsNull() {
            // Act & Assert
            assertThatThrownBy(() -> MessagingClientFactory.createConfiguredClient(null, STRING_CONVERTER))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("AwsMessagingClientConfig must not be null");
        }
        
        @Test
        void shouldThrowIfMessageConverterIsNull() {
            // Arrange
            AwsMessagingClientConfig config = baseConfigBuilder().build();
            
            // Act & Assert
            assertThatThrownBy(() -> MessagingClientFactory.createConfiguredClient(config, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("MessageConverter must not be null");
        }
        
        @Test
        void shouldCreateConfiguredClientWithNonStringMessageConverter() {
            // Arrange: Integer <-> String converter
            MessageConverter<Integer> intConverter = new MessageConverter<Integer>() {
                @Override
                public String toString(Integer value) { return value.toString(); }
                @Override
                public Integer fromString(String message) { return Integer.valueOf(message); }
            };
            AwsMessagingClientConfig config = baseConfigBuilder().build();
            
            // Act
            MessagingClient<Integer> client = MessagingClientFactory.createConfiguredClient(config, intConverter);
            
            // Assert
            assertThat(client).isInstanceOf(SqsMessagingClient.class);
        }
    }
    
    @Nested
    class CreateDefaultClientTests {
        
        @ParameterizedTest
        @NullAndEmptySource
        void shouldThrowIfQueueUrlIsNullOrEmpty(String queueUrl) {
            // Act & Assert
            assertThatThrownBy(() -> MessagingClientFactory.createDefaultClient(queueUrl, STRING_CONVERTER))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Queue URL must not be");
        }
        
        @Test
        void shouldThrowIfMessageConverterIsNull() {
            // Act & Assert
            assertThatThrownBy(() -> MessagingClientFactory.createDefaultClient(VALID_QUEUE_URL, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("MessageConverter must not be null");
        }
        
        @Test
        void shouldCreateDefaultClientWithValidArgs() {
            // Act
            MessagingClient<String> client = MessagingClientFactory.createDefaultClient(VALID_QUEUE_URL, STRING_CONVERTER);
            
            // Assert
            assertThat(client).isInstanceOf(SqsMessagingClient.class);
        }
    }
    
    @Nested
    class CreateExtendedSqsClientTests {
        
        @Test
        void shouldCreateExtendedSqsClientWithValidConfig() {
            // Arrange
            AwsMessagingClientConfig config = baseConfigBuilder().s3BucketName(VALID_S3_BUCKET).build();
            S3Client s3Client = Mockito.mock(S3Client.class);
            
            // Act
            MessagingClient<String> client = MessagingClientFactory.createExtendedSqsClient(config, s3Client, STRING_CONVERTER);
            
            // Assert
            assertThat(client).isInstanceOf(SqsMessagingClient.class);
        }
        
        @Test
        void shouldThrowIfConfigIsNull() {
            // Arrange
            S3Client s3Client = Mockito.mock(S3Client.class);
            
            // Act & Assert
            assertThatThrownBy(() -> MessagingClientFactory.createExtendedSqsClient(null, s3Client, STRING_CONVERTER))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("AwsMessagingClientConfig must not be null");
        }
        
        @Test
        void shouldThrowIfS3ClientIsNull() {
            // Arrange
            AwsMessagingClientConfig config = baseConfigBuilder().s3BucketName(VALID_S3_BUCKET).build();
            
            // Act & Assert
            assertThatThrownBy(() -> MessagingClientFactory.createExtendedSqsClient(config, null, STRING_CONVERTER))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("S3Client must not be null");
        }
        
        @Test
        void shouldThrowIfMessageConverterIsNull() {
            // Arrange
            AwsMessagingClientConfig config = baseConfigBuilder().s3BucketName(VALID_S3_BUCKET).build();
            S3Client s3Client = Mockito.mock(S3Client.class);
            
            // Act & Assert
            assertThatThrownBy(() -> MessagingClientFactory.createExtendedSqsClient(config, s3Client, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("MessageConverter must not be null");
        }
        
        @ParameterizedTest
        @NullAndEmptySource
        void shouldThrowIfS3BucketNameIsNullOrEmpty(String bucketName) {
            // Arrange
            AwsMessagingClientConfig config = baseConfigBuilder().s3BucketName(bucketName).build();
            S3Client s3Client = Mockito.mock(S3Client.class);
            
            // Act & Assert
            assertThatThrownBy(() -> MessagingClientFactory.createExtendedSqsClient(config, s3Client, STRING_CONVERTER))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("S3 bucket name must not be null or empty");
        }
    }

    @Nested
    class CreateDefaultStringClientTests {
        @Test
        void shouldCreateDefaultStringClientWithIdentityConverter() throws Exception {
            // Act
            MessagingClient<String> client = MessagingClientFactory.createDefaultStringClient();

            // Assert type
            assertThat(client).isInstanceOf(SqsMessagingClient.class);

            // Assert internal converter is identity via reflection
            SqsMessagingClient<String> sqsClient = (SqsMessagingClient<String>) client;

            Field converterField = SqsMessagingClient.class.getDeclaredField("messageConverter");
            converterField.setAccessible(true);
            @SuppressWarnings("unchecked")
            MessageConverter<String> converter =
                (MessageConverter<String>) converterField.get(sqsClient);

            assertThat(converter.toString("hello")).isEqualTo("hello");
            assertThat(converter.fromString("world")).isEqualTo("world");

            // Also ensure the underlying SQS client is present
            Field clientField = SqsMessagingClient.class.getDeclaredField("sqsClient");
            clientField.setAccessible(true);
            Object underlying = clientField.get(sqsClient);
            assertThat(underlying).isNotNull();
        }
    }
}