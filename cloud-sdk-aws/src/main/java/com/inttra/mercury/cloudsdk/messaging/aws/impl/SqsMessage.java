package com.inttra.mercury.cloudsdk.messaging.aws.impl;

import com.inttra.mercury.cloudsdk.messaging.api.QueueMessage;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.MessageSystemAttributeName;

import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Implementation of QueueMessage for AWS SQS messages.
 * This class wraps an AWS SQS Message object along with a typed payload.
 *
 * @param <T> The type of the message payload
 */
public final class SqsMessage<T> implements QueueMessage<T> {
    private final Message sqsMessage;
    private final T payload;
    
    public SqsMessage(Message sqsMessage, T payload) {
        this.sqsMessage = sqsMessage;
        this.payload = payload;
    }
    
    /**
     * Retrieves the unique identifier assigned to this message by the messaging system.
     *
     * @return The unique message ID string assigned by SQS
     */
    @Override
    public String getMessageId() {
        return sqsMessage.messageId();
    }
    
    /**
     * Returns the receipt handle associated with this SQS message.
     * The receipt handle is a unique identifier used to acknowledge/delete the message from the queue.
     *
     * @return the receipt handle string of the SQS message
     */
    @Override
    public String getReceiptHandle() {
        return sqsMessage.receiptHandle();
    }
    
    /**
     * Retrieves the payload content of this message.
     *
     * @return The payload of type T contained in this message
     */
    @Override
    public T getPayload() {
        return payload;
    }
    
    /**
     * Retrieves the message attributes from the SQS message.
     * 
     * This method converts AWS-specific message system attributes to a generic Map format.
     * If no attributes are present in the original SQS message, returns an empty map.
     * 
     * @return A Map containing message attributes where the key is the attribute name
     *         as a String and the value is the attribute value. Returns an empty map
     *         if no attributes are present.
     */
    @Override
    public Map<String, String> getAttributes() {
        Map<MessageSystemAttributeName, String> awsAttributes = sqsMessage.attributes();
        if (awsAttributes == null || awsAttributes.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, String> attributes = new HashMap<>();
        awsAttributes.forEach((k, v) -> attributes.put(k.toString(), v));
        return attributes;
    }
    
    /**
     * Retrieves the timestamp when the message was sent to the SQS queue.
     * The timestamp is extracted from the message system attributes.
     *
     * @return an Instant representing when the message was sent, or null if the timestamp
     *         attribute is not a valid number
     */
    @Override
    public Instant getSentTimestamp() {
        String sentTimestamp = sqsMessage.attributes()
            .getOrDefault(MessageSystemAttributeName.SENT_TIMESTAMP, "0");
        try {
            long millis = Long.parseLong(sentTimestamp);
            return Instant.ofEpochMilli(millis);
        } catch (NumberFormatException e) {
            return null;
        }
    }
    
    /**
     * Retrieves the underlying Amazon SQS Message object.
     * 
     * @return The Amazon SQS Message object associated with this wrapper
     */
    public Message getMessage() {
        return this.sqsMessage;
    }
}
