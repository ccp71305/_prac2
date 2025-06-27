package com.inttra.mercury.cloudsdk.notification.workflow;

import com.inttra.mercury.cloudsdk.notification.annotation.Annotations;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventLoggerTest {
    
    @Mock
    private EventPublisher eventPublisher;
    
    @Mock
    private EventGenerator eventGenerator;
    
    @Mock
    private MetaData metaData;
    
    @Mock
    private Event mockEvent;
    
    @Mock
    private Annotations annotations;
    
    @Captor
    private ArgumentCaptor<List<Event>> eventListCaptor;
    
    private EventLogger eventLogger;
    
    private static final String COMPONENT_NAME = "testComponent";
    private static final String RUN_ID = "test-run-123";
    private static final String PICKUP_MESSAGE = "Test pickup message";
    private static final String QUEUE_URL = "https://sqs.example.com/queue";
    private static final LocalDateTime START_DATE_TIME = LocalDateTime.now();
    private static final Event.SubType SUB_TYPE = Event.SubType.START_WORKFLOW; 
    
    @BeforeEach
    void setUp() {
        eventLogger = new EventLogger(eventPublisher, eventGenerator);
        when(eventGenerator.getCloseRunEvent(
            any(MetaData.class),
            any(Event.SubType.class),
            any(String.class),
            any(String.class),
            any(LocalDateTime.class),
            any(String.class),
            any(Boolean.class),
            any(Map.class)
        )).thenReturn(mockEvent);
    }
    
    @Test
    void logCloseRunEvent_WithFailureStatus_ShouldCreateEventWithFailureStatus() {
        // Act
        eventLogger.logCloseRunEvent(
            metaData,
            SUB_TYPE,
            RUN_ID,
            PICKUP_MESSAGE,
            COMPONENT_NAME,
            START_DATE_TIME,
            QUEUE_URL,
            false // failure status
        );
        
        // Assert
        verify(eventGenerator).getCloseRunEvent(
            eq(metaData),
            eq(SUB_TYPE),
            eq(COMPONENT_NAME),
            eq(RUN_ID),
            eq(START_DATE_TIME),
            eq(PICKUP_MESSAGE),
            eq(false),
            any(Map.class)
        );
        
        verify(eventPublisher).publishEvent(eventListCaptor.capture());
        assertThat(eventListCaptor.getValue())
            .hasSize(1)
            .containsExactly(mockEvent);
    }
    
    @Test
    void logCloseRunEvent_WithCustomTokens_ShouldCreateEventWithProvidedTokens() {
        // Arrange
        Map<String, String> customTokens = new HashMap<>();
        customTokens.put("key1", "value1");
        customTokens.put("key2", "value2");
        
        // Act
        eventLogger.logCloseRunEvent(
            metaData,
            SUB_TYPE,
            RUN_ID,
            PICKUP_MESSAGE,
            COMPONENT_NAME,
            START_DATE_TIME,
            true,
            customTokens
        );
        
        // Assert
        verify(eventGenerator).getCloseRunEvent(
            eq(metaData),
            eq(SUB_TYPE),
            eq(COMPONENT_NAME),
            eq(RUN_ID),
            eq(START_DATE_TIME),
            eq(PICKUP_MESSAGE),
            eq(true),
            eq(customTokens)
        );
        
        verify(eventPublisher).publishEvent(eventListCaptor.capture());
        assertThat(eventListCaptor.getValue())
            .hasSize(1)
            .containsExactly(mockEvent);
    }
    
    @Test
    void logCloseRunEvent_WithAnnotations_ShouldCreateEventWithAnnotations() {
        // Arrange
        Map<String, String> customTokens = new HashMap<>();
        
        // Act
        eventLogger.logCloseRunEvent(
            metaData,
            SUB_TYPE,
            RUN_ID,
            PICKUP_MESSAGE,
            COMPONENT_NAME,
            START_DATE_TIME,
            true,
            customTokens,
            annotations
        );
        
        // Assert
        verify(mockEvent).setAnnotations(eq(annotations));
        verify(eventPublisher).publishEvent(eventListCaptor.capture());
        assertThat(eventListCaptor.getValue())
            .hasSize(1)
            .containsExactly(mockEvent);
    }
    
    @Test
    void logCloseRunEvent_WithNullAnnotations_ShouldCreateEventWithoutAnnotations() {
        // Arrange
        Map<String, String> customTokens = new HashMap<>();
        
        // Act
        eventLogger.logCloseRunEvent(
            metaData,
            SUB_TYPE,
            RUN_ID,
            PICKUP_MESSAGE,
            COMPONENT_NAME,
            START_DATE_TIME,
            true,
            customTokens,
            null
        );
        
        // Assert
        verify(mockEvent).setAnnotations(null);
        verify(eventPublisher).publishEvent(eventListCaptor.capture());
        assertThat(eventListCaptor.getValue())
            .hasSize(1)
            .containsExactly(mockEvent);
    }
}

