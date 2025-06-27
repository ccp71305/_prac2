package com.inttra.mercury.cloudsdk.notification.impl;

import com.inttra.mercury.cloudsdk.notification.workflow.Event;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.CreateTopicRequest;
import software.amazon.awssdk.services.sns.model.CreateTopicResponse;
import software.amazon.awssdk.services.sns.model.ListTopicsRequest;
import software.amazon.awssdk.services.sns.model.ListTopicsResponse;
import software.amazon.awssdk.services.sns.model.PublishRequest;
import software.amazon.awssdk.services.sns.model.PublishResponse;
import software.amazon.awssdk.services.sns.model.SnsException;
import software.amazon.awssdk.services.sns.model.SubscribeRequest;
import software.amazon.awssdk.services.sns.model.SubscribeResponse;
import software.amazon.awssdk.services.sns.model.Topic;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SnsServiceTest {
    
    @Mock
    private SnsClient snsClient;
    private SnsService snsService;
    
    private static final String VALID_TOPIC_ARN = "arn:aws:sns:us-east-1:123456789012:MyTopic";
    private static final String VALID_TOPIC_NAME = "MyTopic";
    private static final String VALID_ENDPOINT = "http://example.com";
    private static final String VALID_PROTOCOL = "http";
    private static final String VALID_MESSAGE = "Test message";
    
    @BeforeEach
    void setUp() {
        snsService = new SnsService(snsClient, VALID_TOPIC_ARN);
    }
    
    @Nested
    @DisplayName("Constructor Tests")
    class ConstructorTests {
        @Test
        void shouldThrowExceptionWhenSnsClientIsNull() {
            assertThatThrownBy(() -> new SnsService(null, VALID_TOPIC_ARN))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("SnsClient must not be null");
        }
    }
    
    @Nested
    @DisplayName("Create Topic Tests")
    class CreateTopicTests {
        @ParameterizedTest
        @NullAndEmptySource
        void shouldThrowExceptionForInvalidTopicName(String topicName) {
            assertThatThrownBy(() -> snsService.createTopic(topicName))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Topic name must not be null or empty");
        }
        
        @Test
        void shouldCreateTopicSuccessfully() {
            CreateTopicResponse mockResponse = CreateTopicResponse.builder()
                .topicArn(VALID_TOPIC_ARN)
                .build();
            when(snsClient.createTopic(any(CreateTopicRequest.class))).thenReturn(mockResponse);
            
            String resultArn = snsService.createTopic(VALID_TOPIC_NAME);
            
            assertThat(resultArn).isEqualTo(VALID_TOPIC_ARN);
            ArgumentCaptor<CreateTopicRequest> requestCaptor = ArgumentCaptor.forClass(CreateTopicRequest.class);
            verify(snsClient).createTopic(requestCaptor.capture());
            assertThat(requestCaptor.getValue().name()).isEqualTo(VALID_TOPIC_NAME);
        }
        
        @Test
        void shouldHandleSnsExceptionWhenCreatingTopic() {
            SnsException snsException = (SnsException) SnsException.builder()
                .message("AWS SNS Error")
                .statusCode(400)
                .build();
            
            when(snsClient.createTopic(any(CreateTopicRequest.class)))
                .thenThrow(snsException);
            
            assertThatThrownBy(() -> snsService.createTopic(VALID_TOPIC_NAME))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("SNS error: AWS SNS Error")
                .hasCauseInstanceOf(SnsException.class);
            
        }
        
    }
    
    @Nested
    @DisplayName("Subscribe Tests")
    class SubscribeTests {
        @ParameterizedTest
        @MethodSource("com.inttra.mercury.cloudsdk.notification.impl.SnsServiceTest#invalidSubscriptionParams")
        void shouldThrowExceptionForInvalidSubscriptionParams(String topicArn, String protocol, String endpoint, String expectedMessage) {
            assertThatThrownBy(() -> snsService.subscribe(topicArn, protocol, endpoint))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(expectedMessage);
        }
        
        @Test
        void shouldSubscribeSuccessfully() {
            // Create mock response
            SubscribeResponse mockResponse = SubscribeResponse.builder().build();
            when(snsClient.subscribe(any(SubscribeRequest.class))).thenReturn(mockResponse);
            
            snsService.subscribe(VALID_TOPIC_ARN, VALID_PROTOCOL, VALID_ENDPOINT);
            
            ArgumentCaptor<SubscribeRequest> requestCaptor = ArgumentCaptor.forClass(SubscribeRequest.class);
            verify(snsClient).subscribe(requestCaptor.capture());
            SubscribeRequest capturedRequest = requestCaptor.getValue();
            assertThat(capturedRequest.topicArn()).isEqualTo(VALID_TOPIC_ARN);
            assertThat(capturedRequest.protocol()).isEqualTo(VALID_PROTOCOL);
            assertThat(capturedRequest.endpoint()).isEqualTo(VALID_ENDPOINT);
            
        }
    }
    
    @Nested
    @DisplayName("Publish Tests")
    class PublishTests {
        @ParameterizedTest
        @MethodSource("com.inttra.mercury.cloudsdk.notification.impl.SnsServiceTest#invalidPublishParams")
        void shouldThrowExceptionForInvalidPublishParams(String topicArn, String message, String expectedMessage) {
            assertThatThrownBy(() -> snsService.publish(topicArn, message))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(expectedMessage);
        }

        @Test
        void shouldPublishMessage() {
            PublishRequest expectedRequest = PublishRequest.builder()
                .topicArn(VALID_TOPIC_ARN)
                .message(VALID_MESSAGE)
                .build();

            snsService.publish(VALID_TOPIC_ARN, VALID_MESSAGE);

            verify(snsClient).publish(expectedRequest);
        }
        
        @Test
        void shouldPublishEventsSuccessfully() {
            // Arrange
            Event event = new Event.Builder("workflow1", "parent1", "root1", "event1", LocalDateTime.now()).build();
            List<Event> events = Collections.singletonList(event);
            PublishResponse mockResponse = PublishResponse.builder().build();
            when(snsClient.publish(any(PublishRequest.class))).thenReturn(mockResponse);
            
            // Act
            snsService.publishEvent(events);
            
            // Assert
            ArgumentCaptor<PublishRequest> requestCaptor = ArgumentCaptor.forClass(PublishRequest.class);
            verify(snsClient).publish(requestCaptor.capture());
            
            PublishRequest capturedRequest = requestCaptor.getValue();
            assertThat(capturedRequest.topicArn()).isEqualTo(VALID_TOPIC_ARN);
            assertThat(capturedRequest.message()).contains("workflow1"); // Verify JSON contains event data
        }
        
    }
    
    @Nested
    @DisplayName("List Topics Tests")
    class ListTopicsTests {
        @Test
        void shouldListTopicsSuccessfully() {
            List<String> expectedTopicArns = Arrays.asList(
                "arn:aws:sns:us-east-1:123456789012:Topic1",
                "arn:aws:sns:us-east-1:123456789012:Topic2"
            );
            
            List<Topic> mockTopics = expectedTopicArns.stream()
                .map(arn -> Topic.builder().topicArn(arn).build())
                .collect(java.util.stream.Collectors.toList());
            
            ListTopicsResponse mockResponse = ListTopicsResponse.builder()
                .topics(mockTopics)
                .build();
            
            when(snsClient.listTopics(any(ListTopicsRequest.class))).thenReturn(mockResponse);
            
            List<String> result = snsService.listTopics();
            
            assertThat(result)
                .hasSize(2)
                .containsExactlyElementsOf(expectedTopicArns);
        }
        
        @Test
        void shouldHandleSnsExceptionWhenListingTopics() {
            SnsException snsException = (SnsException) SnsException.builder()
                .message("AWS SNS Error")
                .statusCode(400)
                .build();
            
            when(snsClient.listTopics(any(ListTopicsRequest.class)))
                .thenThrow(snsException);
            
            assertThatThrownBy(() -> snsService.listTopics())
                .isInstanceOf(RuntimeException.class)
                .hasMessage("SNS error: AWS SNS Error")
                .hasCauseInstanceOf(SnsException.class);
        }
    }
    
    // Parameter providers for parameterized tests
    private static Stream<Arguments> invalidSubscriptionParams() {
        return Stream.of(
            Arguments.of(null, VALID_PROTOCOL, VALID_ENDPOINT, "Topic ARN must not be null or empty"),
            Arguments.of(VALID_TOPIC_ARN, null, VALID_ENDPOINT, "Protocol must not be null or empty"),
            Arguments.of(VALID_TOPIC_ARN, VALID_PROTOCOL, null, "Endpoint must not be null or empty")
        );
    }
    
    private static Stream<Arguments> invalidPublishParams() {
        return Stream.of(
            Arguments.of(null, VALID_MESSAGE, "Topic ARN must not be null or empty"),
            Arguments.of(VALID_TOPIC_ARN, null, "Message must not be null or empty")
        );
    }
}