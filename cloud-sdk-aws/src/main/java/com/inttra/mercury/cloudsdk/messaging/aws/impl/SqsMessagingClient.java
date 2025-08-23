package com.inttra.mercury.cloudsdk.messaging.aws.impl;

import com.inttra.mercury.cloudsdk.messaging.api.MessagingClient;
import com.inttra.mercury.cloudsdk.messaging.api.QueueMessage;
import com.inttra.mercury.cloudsdk.messaging.exception.MessagingException;
import com.inttra.mercury.cloudsdk.messaging.model.ReceiveMessageOptions;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.awscore.exception.AwsServiceException;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
import software.amazon.awssdk.services.sqs.model.GetQueueAttributesRequest;
import software.amazon.awssdk.services.sqs.model.GetQueueAttributesResponse;
import software.amazon.awssdk.services.sqs.model.InvalidMessageContentsException;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.MessageAttributeValue;
import software.amazon.awssdk.services.sqs.model.QueueDoesNotExistException;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageResponse;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageResponse;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


/**
 * An implementation of MessagingClient that provides integration with Amazon Simple Queue Service (SQS).
 * This class handles sending, receiving, and managing messages in SQS queues with support for generic message types.
 *
 * <p>The client supports operations such as:
 * <ul>
 *   <li>Sending messages with optional attributes</li>
 *   <li>Receiving messages with configurable batch size and wait time</li>
 *   <li>Listing messages from queues</li>
 *   <li>Deleting messages from queues</li>
 *   <li>Retrieving queue attributes</li>
 * </ul>
 *
 * <p>This implementation includes comprehensive error handling for various AWS-specific exceptions
 * and provides detailed logging of operations.
 *
 * @param <T> The type of message payload that will be sent and received
 *
 * @see MessagingClient
 * @see SqsClient
 * @see MessageConverter
 *
 * @throws MessagingException Wraps various AWS exceptions that may occur during operations
 */
@Slf4j
public class SqsMessagingClient<T> implements MessagingClient<T> {
    
    private final SqsClient sqsClient;
    private final MessageConverter<T> messageConverter;
    
    
    public SqsMessagingClient(SqsClient sqsClient, MessageConverter<T> messageConverter) {
        this.sqsClient = sqsClient;
        this.messageConverter = messageConverter;
    }
    
    /**
     * Sends a message to the specified SQS queue.
     *
     * @param queueUrl The URL of the Amazon SQS queue to which the message is sent
     * @param messageBody The message to send. The message must be convertible to string by the configured message converter
     * @throws MessagingException if there is an error sending the message to the queue
     */
    @Override
    public void sendMessage(String queueUrl, T messageBody) {
        log.debug("Sending message to queue {}: {}", queueUrl, messageBody);
        
        try {
            // Create the SendMessageRequest with the queue URL and message body
            // The message body is converted to string format using the messageConverter
            // This allows for sending complex objects as messages, as long as they can be serialized to string
            SendMessageRequest request = SendMessageRequest.builder()
                .queueUrl(queueUrl)
                .messageBody(messageConverter.toString(messageBody))
                .build();
            
            SendMessageResponse response = sqsClient.sendMessage(request);
            log.debug("Message sent successfully. MessageId: {}", response.messageId());
            
        } catch (Exception e) {
            throw handleException("sendMessage", queueUrl, e);
        }
    }
    
    /**
     * Sends a message to the specified SQS queue with the provided message body and attributes.
     *
     * @param queueUrl   The URL of the Amazon SQS queue to send the message to
     * @param messageBody The message body to be sent to the queue. This will be converted to string using messageConverter
     * @param attributes A map of message attributes to attach to the message. Each attribute will be converted to 
     *                  a MessageAttributeValue with String data type
     * @throws MessagingException if there is an error sending the message to SQS. The original exception will be wrapped
     *                         and handled by handleException method
     */
    @Override
    public void sendMessage(String queueUrl, T messageBody, Map<String, String> attributes) {
        log.debug("Sending message to queue {} with attributes: {}", queueUrl, attributes);
        
        try {
            Map<String, MessageAttributeValue> messageAttributes = attributes.entrySet().stream()
                .collect(Collectors.toMap(
                    Map.Entry::getKey,
                    entry -> MessageAttributeValue.builder()
                        .dataType("String")
                        .stringValue(entry.getValue())
                        .build()
                ));
            
            // Create the SendMessageRequest with the queue URL, message body, and attributes
            // The message body is converted to string format using the messageConverter
            // This allows for sending complex objects as messages, as long as they can be serialized to string
            SendMessageRequest request = SendMessageRequest.builder()
                .queueUrl(queueUrl)
                .messageBody(messageConverter.toString(messageBody)) 
                .messageAttributes(messageAttributes)
                .build();
            
            sqsClient.sendMessage(request);
            
            log.debug("Sent message to queue {} with attributes: {}", queueUrl, attributes);
            
        } catch (Exception e) {
            throw handleException("sendMessage", queueUrl, e);
        }
        
    }
    
    /**
     * Retrieves a list of messages from the specified SQS queue.
     *
     * @param queueUrl The URL of the Amazon SQS queue to receive messages from
     * @param maxMessages The maximum number of messages to retrieve (1-10)
     * @param waitTimeSeconds The duration (in seconds) for which the call waits for a message to arrive in the queue before returning
     * @return List of QueueMessage objects containing the retrieved messages
     * @throws MessagingException if an error occurs while retrieving messages
     */
    @Override
    public List<QueueMessage<T>> listMessages(String queueUrl, int maxMessages, int waitTimeSeconds) {
        log.debug("Listing messages from queue {}: maxMessages={}, waitTime={}s", queueUrl, maxMessages, waitTimeSeconds);
        
        try {
            ReceiveMessageRequest request = ReceiveMessageRequest.builder()
                .queueUrl(queueUrl)
                .maxNumberOfMessages(maxMessages)
                .waitTimeSeconds(waitTimeSeconds)
                .build();
            
            ReceiveMessageResponse response = sqsClient.receiveMessage(request);
            
            // Convert the received messages to QueueMessage objects using the messageConverter
            // This allows for handling messages of type T, which can be any object that the messageConverter can serialize/deserialize
            // The messages are wrapped in SqsMessage which implements QueueMessage
            // The messages are converted to QueueMessage<T> using the convertToQueueMessage method
            // This method uses the messageConverter to convert the message body to type T
            List<QueueMessage<T>> messages = response.messages().stream()
                .map(this::convertToQueueMessage)
                .toList();
            
            log.debug("Listed {} messages from queue {}", messages.size(), queueUrl);
            return messages;
            
        } catch (Exception e) {
            throw handleException("listMessages", queueUrl, e);
        }
    }
    
    /**
     * Receives messages from an Amazon SQS queue.
     * 
     * @param queueUrl The URL of the Amazon SQS queue to receive messages from
     * @param maxMessages The maximum number of messages to return. Amazon SQS never returns more messages 
     *                   than this value but might return fewer.
     * @param waitTimeSeconds The duration (in seconds) for which the call will wait for a message to arrive 
     *                       in the queue before returning. If a message is available, the call will return 
     *                       sooner than WaitTimeSeconds.
     * @return A list of QueueMessage objects containing the received messages
     */
    @Override
    public List<QueueMessage<T>> receiveMessages(String queueUrl, int maxMessages, int waitTimeSeconds) {
        ReceiveMessageResponse response = sqsClient.receiveMessage(ReceiveMessageRequest.builder()
            .queueUrl(queueUrl)
            .maxNumberOfMessages(maxMessages)
            .waitTimeSeconds(waitTimeSeconds)
            .build());
        
        return response.messages().stream()
            .map(this::convertToQueueMessage)
            .collect(Collectors.toList());
    }
    
    /**
     * Receives messages from the specified SQS queue according to the provided options.
     *
     * @param options The options for receiving messages, including queue URL, maximum number of messages to receive,
     *               and wait time in seconds
     * @return List of received queue messages converted to the parameterized type T
     * @throws MessagingException if an error occurs while receiving messages from the queue
     */
    @Override
    public List<QueueMessage<T>> receiveMessages(ReceiveMessageOptions options) {
        log.debug("Receiving messages from queue {}: maxMessages={}, waitTime={}s",
            options.getQueueUrl(), options.getMaxMessages(), options.getWaitTimeSeconds());
        
        try {
            ReceiveMessageRequest request = ReceiveMessageRequest.builder()
                .queueUrl(options.getQueueUrl())
                .maxNumberOfMessages(options.getMaxMessages())
                .waitTimeSeconds(options.getWaitTimeSeconds())
                .build();
            
            ReceiveMessageResponse response = sqsClient.receiveMessage(request);
            
            // Convert the received messages to QueueMessage objects using the messageConverter
            // This allows for handling messages of type T, which can be any object that the messageConverter can serialize/deserialize
            // The messages are wrapped in SqsMessage which implements QueueMessage
            // The messages are converted to QueueMessage<T> using the convertToQueueMessage method
            // This method uses the messageConverter to convert the message body to type T
            // The messages are collected into a List<QueueMessage<T>>
            List<QueueMessage<T>> messages = response.messages().stream()
                .map(this::convertToQueueMessage)
                .toList();
            
            log.debug("Received {} messages from queue {}", messages.size(), options.getQueueUrl());
            return messages;
            
        } catch (Exception e) {
            throw handleException("receiveMessages", options.getQueueUrl(), e);
        }
    }
    
    /**
     * Deletes a message from the specified SQS queue using its receipt handle.
     * 
     * @param queueUrl The URL of the Amazon SQS queue from which the message is to be deleted
     * @param receiptHandle A token representing the specific instance of receiving the message that needs to be deleted
     * @throws MessagingException if an error occurs while attempting to delete the message from the queue
     */
    @Override
    public void deleteMessage(String queueUrl, String receiptHandle) {
        log.debug("Deleting message from queue {} with receiptHandle={}", queueUrl, receiptHandle);
        
        try {
            DeleteMessageRequest request = DeleteMessageRequest.builder()
                .queueUrl(queueUrl)
                .receiptHandle(receiptHandle)
                .build();
            
            sqsClient.deleteMessage(request);
            
            log.debug("Deleted message from queue {} with receiptHandle={}", queueUrl, receiptHandle);
            
        } catch (Exception e) {
            throw handleException("deleteMessage", queueUrl, e);
        }
    }
    
    
    /**
     * Retrieves all attributes for the specified Amazon SQS queue.
     *
     * @param queueUrl The URL of the Amazon SQS queue to retrieve attributes for
     * @return A map containing the queue's attributes where the key is the attribute name
     *         and the value is the attribute value as a string
     * @throws MessagingException if an error occurs while retrieving the queue attributes
     */
    @Override
    public Map<String, String> getQueueAttributes(String queueUrl) {
        log.debug("Retrieving attributes for queue {}", queueUrl);
        
        try {
            GetQueueAttributesRequest request = GetQueueAttributesRequest.builder()
                .queueUrl(queueUrl)
                .attributeNamesWithStrings("All")
                .build();
            
            GetQueueAttributesResponse response = sqsClient.getQueueAttributes(request);
            
            Map<String, String> attributes = response.attributesAsStrings();
            
            log.debug("Retrieved {} attributes for queue {}", attributes.size(), queueUrl);
            return attributes;
            
        } catch (Exception e) {
            throw handleException("getQueueAttributes", queueUrl, e);
        }
    }
    
    /**
     * Handles exceptions that occur during SQS operations and converts them into MessagingException.
     *
     * @param operation The SQS operation being performed when the exception occurred
     * @param queueUrl The URL of the SQS queue involved in the operation
     * @param e The exception that was caught
     * @return A MessagingException with an appropriate error message and the original exception as cause
     *
     * @throws MessagingException Wraps the original exception with a descriptive message based on the exception type:
     *         - InvalidMessageContentsException: Invalid message content
     *         - UnsupportedOperationException: Operation not supported for FIFO queues
     *         - QueueDoesNotExistException: When the specified queue doesn't exist
     *         - AwsServiceException: For AWS service-related errors
     *         - SdkClientException: For client-side errors like network issues
     *         - Other exceptions: Unexpected SDK errors
     */
    private MessagingException handleException(String operation, String queueUrl, Exception e) {
        String message;
        if (e instanceof  InvalidMessageContentsException) {
            message = "Invalid message content";
        } else if (e instanceof UnsupportedOperationException) {
            message = "Operation not supported for FIFO queues";
        } else if (e instanceof QueueDoesNotExistException) {
            message = String.format("Queue %s does not exist", queueUrl);
        } else if (e instanceof AwsServiceException) {
            final String awsMessage = e.getMessage();
            message = String.format("AWS service error: %s", (awsMessage == null || awsMessage.isEmpty()) ? null : awsMessage);
        } else if (e instanceof SdkClientException) {
            message = "Client-side error (network/retry issues)";
        } else {
            String opDesc = OPERATION_DESCRIPTIONS.getOrDefault(operation, operation);
            message = String.format("Unexpected SDK error while %s queue %s", opDesc, queueUrl);
        }
        log.error(message, e);
        return new MessagingException(message, e);
    }
    
    /**
     * Converts messages between String representation and a specified type T.
     * This interface provides methods for bidirectional conversion of messages.
     *
     * @param <T> The type of object to convert to/from String
     */
    public interface MessageConverter<T> {
        T fromString(String value);
        String toString(T value);
    }

    /**
     * Converts an AWS SQS Message to a generic QueueMessage.
     * 
     * @param message The AWS SQS Message to be converted
     * @return A QueueMessage containing the converted payload
     */
    private QueueMessage<T> convertToQueueMessage(Message message) {
        T payload = messageConverter.fromString(message.body());
        return new SqsMessage<>(message, payload);
    }
    
    private static final Map<String, String> OPERATION_DESCRIPTIONS = Map.of(
        "sendMessage", "sending to",
        "listMessages", "listing from",
        "receiveMessages", "receiving from",
        "deleteMessage", "deleting from",
        "getQueueAttributes", "retrieving attributes for"
    );
    
}
