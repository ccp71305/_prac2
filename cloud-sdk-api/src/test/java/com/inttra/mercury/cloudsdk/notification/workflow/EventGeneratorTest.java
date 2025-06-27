package com.inttra.mercury.cloudsdk.notification.workflow;

import com.inttra.mercury.cloudsdk.notification.util.RandomGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventGeneratorTest {
    
    private EventGenerator eventGenerator;
    
    @Mock
    private Clock clock;
    
    @Mock
    private RandomGenerator randomGenerator;
    
    @Mock
    private MetaData metaData;
    
    private static final String COMPONENT = "testComponent";
    private static final String RUN_ID = "test-run-123";
    private static final String PICKUP_MESSAGE = "Test pickup message";
    private static final String EVENT_ID = "test-event-id";
    private static final String WORKFLOW_ID = "workflow-123";
    private static final String PARENT_WORKFLOW_ID = "parent-workflow-123";
    private static final String ROOT_WORKFLOW_ID = "root-workflow-123";
    private static final LocalDateTime START_TIME = LocalDateTime.of(2025, 6, 26, 10, 0);
    private static final LocalDateTime END_TIME = LocalDateTime.of(2025, 6, 26, 10, 30);
    
    @BeforeEach
    void setUp() {
        // Fix the clock to return a specific instant
        Instant fixedInstant = END_TIME.atZone(ZoneId.systemDefault()).toInstant();
        when(clock.instant()).thenReturn(fixedInstant);
        when(clock.getZone()).thenReturn(ZoneId.systemDefault());
        
        when(randomGenerator.randomEventId()).thenReturn(EVENT_ID);
        
        // Setup WorkflowAware mock
        when(metaData.getWorkflowId()).thenReturn(WORKFLOW_ID);
        when(metaData.getParentWorkflowId()).thenReturn(PARENT_WORKFLOW_ID);
        when(metaData.getRootWorkflowId()).thenReturn(ROOT_WORKFLOW_ID);
        when(metaData.toJsonString()).thenReturn("{}");
        
        eventGenerator = new EventGenerator(clock, randomGenerator);
    }
    
    @Test
    void getCloseRunEvent_WithSuccessStatus_ShouldCreateCorrectEvent() {
        // Arrange
        Map<String, String> tokens = new HashMap<>();
        tokens.put("key1", "value1");
        
        // Act
        Event event = eventGenerator.getCloseRunEvent(
            metaData,
            null,
            COMPONENT,
            RUN_ID,
            START_TIME,
            PICKUP_MESSAGE,
            true,
            tokens
        );
        
        // Assert
        assertThat(event).isNotNull();
        assertThat(event.getType()).isEqualTo(EventGenerator.CLOSE_RUN);
        assertThat(event.getStatus()).isEqualTo("success");
        assertThat(event.getComponent()).isEqualTo(COMPONENT);
        assertThat(event.getRunTag()).isEqualTo(COMPONENT + "Run");
        assertThat(event.getRunId()).isEqualTo(RUN_ID);
        assertThat(event.getStartTimestamp()).isEqualTo(START_TIME);
        assertThat(event.getEndTimestamp()).isEqualTo(END_TIME);
        assertThat(event.getEventId()).isEqualTo(EVENT_ID);
        assertThat(event.getTokens()).containsEntry("key1", "value1");
    }
    
    @Test
    void getCloseRunEvent_WithFailureStatus_ShouldCreateCorrectEvent() {
        // Arrange
        Map<String, String> tokens = new HashMap<>();
        
        // Act
        Event event = eventGenerator.getCloseRunEvent(
            metaData,
            null,
            COMPONENT,
            RUN_ID,
            START_TIME,
            PICKUP_MESSAGE,
            false,
            tokens
        );
        
        // Assert
        assertThat(event).isNotNull();
        assertThat(event.getStatus()).isEqualTo("failure");
    }
    
    @Test
    void getCloseRunEvent_WithSubType_ShouldIncludeSubType() {
        // Arrange
        Map<String, String> tokens = new HashMap<>();
        
        // Act
        Event event = eventGenerator.getCloseRunEvent(
            metaData,
            Event.SubType.START_WORKFLOW,
            COMPONENT,
            RUN_ID,
            START_TIME,
            PICKUP_MESSAGE,
            true,
            tokens
        );
        
        // Assert
        assertThat(event).isNotNull();
        assertThat(event.getSubType()).isEqualTo("startWorkflow");
    }
    
    @Test
    void getCloseRunEvent_WithNullTokenValues_ShouldSkipNullValues() {
        // Arrange
        Map<String, String> tokens = new HashMap<>();
        tokens.put("validKey", "validValue");
        tokens.put("nullKey", null);
        tokens.put(null, "nullKeyValue");
        
        // Act
        Event event = eventGenerator.getCloseRunEvent(
            metaData,
            null,
            COMPONENT,
            RUN_ID,
            START_TIME,
            PICKUP_MESSAGE,
            true,
            tokens
        );
        
        // Assert
        assertThat(event.getTokens())
            .containsEntry("validKey", "validValue")
            .doesNotContainKey("nullKey")
            .doesNotContainKey(null);
    }
}
