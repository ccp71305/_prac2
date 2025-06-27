package com.inttra.mercury.cloudsdk.notification.workflow;

import java.util.List;

/**
 * A functional interface responsible for publishing events to a target destination.
 * This interface defines a single method for publishing a list of events.
 * The implementation of this interface should handle the logic for sending events
 * to the appropriate destination, such as a message queue, event bus, or any other
 * notification system.
 */
@FunctionalInterface
public interface EventPublisher {
    void publishEvent(List<Event> events);
}
