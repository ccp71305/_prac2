package com.inttra.mercury.messaging.logging;

import com.inttra.mercury.messaging.model.Event;

import java.util.List;

@FunctionalInterface
public interface EventPublisher {
    void publishEvent(List<Event> events);
}
