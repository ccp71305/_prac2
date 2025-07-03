package com.inttra.mercury.cloudsdk.messaging.aws.impl;

import com.google.common.base.Strings;
import com.inttra.mercury.cloudsdk.messaging.api.Listener;
import com.inttra.mercury.cloudsdk.messaging.api.MessagingClient;
import com.inttra.mercury.cloudsdk.messaging.api.QueueMessage;
import com.inttra.mercury.cloudsdk.messaging.model.ReceiveMessageOptions;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.sqs.model.Message;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Collectors;


/**
 * A listener implementation for Amazon Simple Queue Service (SQS) that handles message polling and processing.
 * This class provides functionality to continuously poll an SQS queue for messages and process them using
 * a provided task processor.
 *
 * <p>The listener supports both short and long polling through configurable wait times:
 * <ul>
 *   <li>0 seconds: Short polling (immediate return)
 *   <li>1-20 seconds: Long polling (waits for messages)
 * </ul>
 *
 * <p>The listener runs in a continuous loop until explicitly shutdown or interrupted. It handles message
 * reception, processing, and deletion through the configured messaging client and task processor.
 *
 * @param <T> The type parameter for the message payload
 *
 * @see Listener
 * @see MessagingClient
 * @see Message
 */
@Slf4j
public class SqsListener<T> implements Listener {
    private final MessagingClient<T> messagingClient;
    private final int waitTimeSeconds;
    private final BiConsumer<List<Message>, Consumer<Message>> taskProcessor;
    private final String queueUrl;
    private final int maxNumberOfMessages;
    private volatile boolean interrupted = false;
    
    /**
     * Constructs a new SQS (Simple Queue Service) listener.
     *
     * @param messagingClient      The messaging client used for SQS operations
     * @param waitTimeSeconds      The duration (in seconds) for which the receive request waits for a message to arrive
     * @param maxNumberOfMessages  The maximum number of messages to return in a single request
     * @param queueUrl            The URL of the Amazon SQS queue to listen to
     * @param taskProcessor       BiConsumer that processes the received messages and handles message consumption
     * @throws IllegalArgumentException if queueUrl is null or empty
     */
    public SqsListener(MessagingClient<T> messagingClient, 
                       int waitTimeSeconds, 
                       int maxNumberOfMessages,
                       String queueUrl, 
                       BiConsumer<List<Message>, Consumer<Message>> taskProcessor) {
        this.messagingClient = messagingClient;
        this.waitTimeSeconds = waitTimeSeconds;
        this.taskProcessor = taskProcessor;
        this.maxNumberOfMessages = maxNumberOfMessages;
        
        if (Strings.isNullOrEmpty(queueUrl)) {
            throw new IllegalArgumentException("Queue URL cannot be null or empty.");
        } else {
            this.queueUrl = queueUrl;
        }
    }
    
    /**
     * Processes a batch of queue messages by submitting them to the task processor.
     * For each message successfully processed, it is deleted from the SQS queue.
     * 
     * @param queueMessages A list of queue messages to be processed
     * @throws IllegalStateException if any message in the list is not an instance of SqsMessage
     */
    private void submitMessage(List<QueueMessage<T>> queueMessages) {
        if (!queueMessages.isEmpty()) {

            /**
             * A map that associates SQS message receipt handles with their corresponding QueueMessage objects.
             * The receipt handle is used as the key to uniquely identify messages for deletion or visibility timeout extensions.
             * 
             * @param <T> The type of payload contained in the QueueMessage
             */
            Map<String, QueueMessage<T>> receiptHandleToMessage = new HashMap<>();
            
            List<Message> messages = queueMessages.stream()
                .map(qm -> {
                    if (qm instanceof SqsMessage<T> sqsMessage) {
                        Message msg = sqsMessage.getMessage();
                        receiptHandleToMessage.put(msg.receiptHandle(), qm);
                        return msg;
                    }
                    throw new IllegalStateException("Expected SqsMessage but got: " + qm.getClass());
                })
                .collect(Collectors.toList());
            
            taskProcessor.accept(messages, message -> {
                QueueMessage<T> qm = receiptHandleToMessage.get(message.receiptHandle());
                if (qm != null) {
                    messagingClient.deleteMessage(queueUrl, qm.getReceiptHandle());
                }
            });
        }
    }
    
    private ReceiveMessageOptions createReceiveMessageOptions() {
        return ReceiveMessageOptions.builder()
            .queueUrl(queueUrl)
            .maxMessages(maxNumberOfMessages)
            .waitTimeSeconds(waitTimeSeconds)
            .build();
    }
    
    /**
     * Polls messages from the queue based on provided options and submits them for processing.
     *
     * @param options The options for receiving messages from the queue, including parameters like
     *                visibility timeout, wait time, and maximum number of messages
     * @throws Exception If an error occurs while polling messages from the queue or during message processing
     */
    void pollAndExecute(ReceiveMessageOptions options) throws Exception {
        List<QueueMessage<T>> messages = messagingClient.receiveMessages(options);
        submitMessage(messages);
    }
    
    /**
     * Starts the SQS message listening process. This method continuously polls the specified SQS queue
     * for messages until the listener is stopped.
     * 
     * The method runs in a loop that:
     * - Creates receive message options for SQS polling
     * - Polls the queue and processes received messages
     * - Handles interruption signals to allow graceful shutdown
     * - Logs any exceptions that occur during message processing
     * 
     * If interrupted, the method will set the interrupted flag and allow the thread to terminate.
     * Any other exceptions are logged but the listener continues to run until explicitly stopped.
     * 
     * @throws InterruptedException if the thread is interrupted while waiting
     */
    @Override
    public void startup() {
        while (isNotStopped()) {
            try {
                while (isNotStopped()) {
                    ReceiveMessageOptions options = createReceiveMessageOptions();
                    pollAndExecute(options);
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                interrupted = true;
            } catch (Exception ex) {
                log.error("Exception in SQS Listener for queue {}: {}", queueUrl, ex.getMessage(), ex);
            }
        }
        log.debug("SQS listener stopped for queue {}", queueUrl);
    }
    
    /**
     * Interrupts the SQS listener by setting the interrupted flag to true.
     * This method allows graceful shutdown of the listener by stopping message processing.
     */
    @Override
    public void shutdown() {
        interrupted = true;
    }
    
    /**
     * Checks if the current thread is still active and not interrupted.
     * 
     * @return true if the thread is running and not interrupted, false otherwise
     */
    boolean isNotStopped() {
        return !Thread.currentThread().isInterrupted() && !interrupted;
    }
}
