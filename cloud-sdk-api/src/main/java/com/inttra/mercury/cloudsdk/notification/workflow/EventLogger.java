package com.inttra.mercury.cloudsdk.notification.workflow;

import com.google.common.collect.ImmutableMap;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.inttra.mercury.cloudsdk.notification.model.Annotations;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Map;

import static com.inttra.mercury.cloudsdk.notification.workflow.EventGenerator.DROP_OFF_QUEUE;

@Singleton
@Slf4j
public class EventLogger {
    
    private final EventPublisher eventPublisher;
    private final EventGenerator eventGenerator;
    
    @Inject
    public EventLogger(final EventPublisher eventPublisher, final EventGenerator eventGenerator) {
        this.eventPublisher = eventPublisher;
        this.eventGenerator = eventGenerator;
    }
    
    public void logCloseRunEvent(final MetaData metaData,
                                 final Event.SubType subType,
                                 final String runId,
                                 final String pickupMessage,
                                 final String componentName,
                                 final LocalDateTime startDateTime,
                                 final String queueURL,
                                 final boolean success) {
        logCloseRunEvent(
            metaData,
            subType,
            runId,
            pickupMessage,
            componentName,
            startDateTime,
            success,
            ImmutableMap.of(DROP_OFF_QUEUE, queueURL));
    }
    
    public void logCloseRunEvent(final MetaData metaData,
                                 final Event.SubType subType,
                                 final String runId,
                                 final String pickupMessage,
                                 final String componentName,
                                 final LocalDateTime startDateTime,
                                 final boolean success,
                                 final Map<String, String> tokens) {
        logCloseRunEvent(
            metaData,
            subType,
            runId,
            pickupMessage,
            componentName,
            startDateTime,
            success,
            tokens,
            null
        );
    }
    
    public void logCloseRunEvent(final MetaData metaData,
                                 final Event.SubType subType,
                                 final String runId,
                                 final String pickupMessage,
                                 final String componentName,
                                 final LocalDateTime startDateTime,
                                 final boolean success,
                                 final Map<String, String> tokens,
                                 final Annotations annotations) {
        
        final Event closeRunEvent = eventGenerator.getCloseRunEvent(
            metaData,
            subType,
            componentName,
            runId,
            startDateTime,
            pickupMessage,
            success,
            tokens
        );
        closeRunEvent.setAnnotations(annotations);
        eventPublisher.publishEvent(Arrays.asList(closeRunEvent));
        
        log.debug("Published CLOSE_RUN_EVENT message: {}", closeRunEvent);
    }
}
