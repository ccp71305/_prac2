package com.inttra.mercury.cloudsdk.notification.workflow;

import com.google.common.collect.ImmutableMap;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.inttra.mercury.cloudsdk.notification.util.RandomGenerator;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * A singleton class responsible for generating workflow-related events.
 * This class provides functionality to create standardized event objects for workflow operations.
 *
 * The EventGenerator requires a Clock and RandomGenerator for timestamp and event ID generation.
 * It supports creation of various event types including close run events with configurable parameters.
 * The generated events include metadata, component information, run identifiers, and status indicators.
 */
@Singleton
public class EventGenerator {
    
    public static final String CLOSE_RUN = "closeRun";
    public static final String DROP_OFF_QUEUE = "dropOffQueue";
    private static final String SYSTEM = "system";
    private static final String STATUS_SUCCESS = "success";
    private static final String STATUS_FAILURE = "failure";
    private static final String RUN_POSTFIX = "Run";
    public static final String PICK_UP_QUEUE = "pickupQueue";
    
    private final Clock clock;
    private final RandomGenerator randomGenerator;
    
    @Inject
    public EventGenerator(final Clock clock, final RandomGenerator randomGenerator) {
        this.clock = clock;
        this.randomGenerator = randomGenerator;
    }
    
    public Event getCloseRunEvent(final MetaData metaData,
                                  final Event.SubType subType,
                                  final String component,
                                  final String runId,
                                  final LocalDateTime startTimestamp,
                                  final String pickupMessage,
                                  final boolean success,
                                  final Map<String, String> tokens) {
        
        ImmutableMap.Builder<String, String> mapBuilder = ImmutableMap.builder();
        tokens.forEach((key, value) -> {
            if (value != null && key != null) {
                mapBuilder.put(key, value);
            }
        });
        
        Event.Builder builder = eventFromWorkflowAware(metaData)
            .setCategory(SYSTEM)
            .setComponent(component)
            .setRunTag(component + RUN_POSTFIX)
            .setRunId(runId)
            .setType(CLOSE_RUN)
            .setStatus(success ? STATUS_SUCCESS : STATUS_FAILURE)
            .setEventContentFromJsonString(metaData.toJsonString())
            .setPickupMessage(pickupMessage)
            .setStartTimestamp(startTimestamp)
            .setEndTimestamp(LocalDateTime.now(clock))
            .setTokens(mapBuilder.build());
        
        if(subType != null) {
            builder.setSubType(subType.getName());
        }
        return builder.build();
    }
    
    private Event.Builder eventFromWorkflowAware(final WorkflowAware workflowAware) {
        return new Event.Builder(
            workflowAware.getWorkflowId(),
            workflowAware.getParentWorkflowId(),
            workflowAware.getRootWorkflowId(),
            randomGenerator.randomEventId(),
            LocalDateTime.now(clock));
    }
}
