package com.inttra.mercury.cloudsdk.notification.workflow;

import java.util.List;

@FunctionalInterface
public interface EventPublisher {
    void publishEvent(List<Event> events);
}
