package com.inttra.mercury.cloudsdk.messaging.api;

import com.inttra.mercury.cloudsdk.messaging.model.ReceiveMessageOptions;

import java.util.List;
import java.util.Map;

/**
 * Interface defining operations for interacting with a messaging system.
 * Provides methods for sending, receiving, and managing messages in queues.
 *
 * @param <T> The type of message body that will be sent and received
 */
public interface MessagingClient<T> {
    /**
     * Sends a message to the specified queue URL.
     *
     * @param queueUrl    The URL of the queue to send the message to
     * @param messageBody The body of the message to send
     */
    void sendMessage(String queueUrl, T messageBody);
    
    /**
     * Sends a message with attributes to the specified queue URL.
     *
     * @param queueUrl      The URL of the queue to send the message to
     * @param messageBody   The body of the message to send
     * @param attributes    A map of attributes associated with the message
     */
    void sendMessage(String queueUrl, T messageBody, Map<String, String> attributes);
    
    /**
     * Deletes a message from the specified queue using its receipt handle.
     *
     * @param queueUrl       The URL of the queue from which to delete the message
     * @param receiptHandle  The receipt handle of the message to delete
     */
    void deleteMessage(String queueUrl, String receiptHandle);
    
    /**
     * Lists messages in the specified queue.
     *
     * @param queueUrl        The URL of the queue to list messages from
     * @param maxMessages     The maximum number of messages to return
     * @param waitTimeSeconds The duration (in seconds) to wait for messages if none are available
     * @return A list of messages in the queue
     */
    List<QueueMessage<T>> listMessages(String queueUrl, int maxMessages, int waitTimeSeconds);
    
    /**
     * Receives messages from the specified queue with options.
     *
     * @param options The options for receiving messages, including queue URL, max messages, and wait time
     * @return A list of received messages
     */
    List<QueueMessage<T>> receiveMessages(ReceiveMessageOptions options);
    
    /**
     * Receives messages from the specified queue with default options.
     *
     * @param queueUrl        The URL of the queue to receive messages from
     * @param maxMessages     The maximum number of messages to receive
     * @param waitTimeSeconds The duration (in seconds) to wait for messages if none are available
     * @return A list of received messages
     */
    default List<QueueMessage<T>> receiveMessages(String queueUrl, int maxMessages, int waitTimeSeconds) {
        return receiveMessages(ReceiveMessageOptions.builder()
            .queueUrl(queueUrl)
            .maxMessages(maxMessages)
            .waitTimeSeconds(waitTimeSeconds)
            .build());
    }
    
    /**
     * Gets the attributes of the specified queue.
     *
     * @param queueUrl The URL of the queue to get attributes from
     * @return A map of attributes associated with the queue
     */
    Map<String, String> getQueueAttributes(String queueUrl);
    
}
