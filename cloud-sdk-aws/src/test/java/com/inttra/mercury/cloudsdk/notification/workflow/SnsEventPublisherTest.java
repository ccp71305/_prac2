package com.inttra.mercury.cloudsdk.notification.workflow;

import com.inttra.mercury.cloudsdk.notification.api.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class SnsEventPublisherTest {
    
    private NotificationService notificationService;
    private SnsEventPublisher publisher;
    private final String topicArn = "arn:aws:sns:us-east-1:123456789012:MyTopic";
    
    @BeforeEach
    void setUp() {
        notificationService = mock(NotificationService.class);
        publisher = new SnsEventPublisher(topicArn, notificationService);
    }
    
    @Test
    void shouldPublishEventsSuccessfully() {
        Event event = new Event.Builder("workflow1", "parent1", "root1", "event1", LocalDateTime.now()).build();
        List<Event> events = Collections.singletonList(event);
        
        publisher.publishEvent(events);
        
        verify(notificationService).publish(eq(topicArn), anyString());
    }
    
    @Test
    void shouldThrowExceptionForNullEventsList() {
        assertThatThrownBy(() -> publisher.publishEvent(null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Events list must not be null");
    }
    
    @Test
    void shouldLogErrorIfPublishThrows() {
        Event event = new Event.Builder("workflow1", "parent1", "root1", "event1", LocalDateTime.now()).build();
        List<Event> events = Collections.singletonList(event);
        
        doThrow(new RuntimeException("fail")).when(notificationService)
            .publish(anyString(), anyString());
        
        // Should not throw, just log error
        publisher.publishEvent(events);
        
        verify(notificationService).publish(eq(topicArn), anyString());
    }
}