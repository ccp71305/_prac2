package com.inttra.mercury.cloudsdk.messaging.api;

import java.time.Instant;
import java.util.Map;

/**
 * Represents a message in a queue system with associated metadata and payload.
 *
 * @param <T> The type of the payload contained in the message
 */
public interface QueueMessage<T> {
    String getMessageId();
    String getReceiptHandle();
    T getPayload();
    Map<String, String> getAttributes();
    Instant getSentTimestamp();
}
