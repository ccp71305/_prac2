package com.inttra.mercury.cloudsdk.notification.workflow;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;
import software.amazon.awssdk.services.sns.model.PublishResponse;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SnsEventPublisherTest {
    
    @Mock
    private SnsClient snsClient;
    private SnsEventPublisher publisher;
    private final String TOPIC_ARN = "arn:aws:sns:us-east-1:123456789012:MyTopic";
    
    @BeforeEach
    void setUp() {
        publisher = new SnsEventPublisher(TOPIC_ARN, snsClient);
    }
    
    @Test
    @DisplayName("Should publish events successfully")
    void shouldPublishEventsSuccessfully() {
        Event event = new Event.Builder("workflow1", "parent1", "root1", "event1", LocalDateTime.now()).build();
        List<Event> events = Collections.singletonList(event);
        
        PublishResponse mockResponse = PublishResponse.builder().build();
        when(snsClient.publish(any(PublishRequest.class))).thenReturn(mockResponse);
        
        // Act
        publisher.publishEvent(events);
        
        // Assert
        ArgumentCaptor<PublishRequest> requestCaptor = ArgumentCaptor.forClass(PublishRequest.class);
        verify(snsClient).publish(requestCaptor.capture());
        PublishRequest capturedRequest = requestCaptor.getValue();
        
        assertThat(capturedRequest.topicArn()).isEqualTo(TOPIC_ARN);
        assertThat(capturedRequest.message()).contains("workflow1");
    }
    
    @Test
    @DisplayName("Should throw exception for null events list")
    void shouldThrowExceptionForNullEventsList() {
        assertThatThrownBy(() -> publisher.publishEvent(null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Events list must not be null");
    }
    
    @Test
    @DisplayName("Should log error if publish throws exception")
    void shouldLogErrorIfPublishThrowsException() {
        // Arrange
        Event event = new Event.Builder("workflow1", "parent1", "root1", "event1", LocalDateTime.now()).build();
        List<Event> events = Collections.singletonList(event);
        when(snsClient.publish(any(PublishRequest.class))).thenThrow(new RuntimeException("Publish failed"));
        
        // Act & Assert
        publisher.publishEvent(events);
        
        verify(snsClient).publish(any(PublishRequest.class));
    }
}