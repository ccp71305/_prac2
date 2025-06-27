package com.inttra.mercury.cloudsdk.notification.impl;

import com.inttra.mercury.cloudsdk.notification.api.NotificationService;
import com.inttra.mercury.cloudsdk.notification.exception.SnsExceptionHandler;
import com.inttra.mercury.cloudsdk.notification.workflow.Event;
import com.inttra.mercury.cloudsdk.notification.workflow.SnsEventPublisher;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.CreateTopicRequest;
import software.amazon.awssdk.services.sns.model.CreateTopicResponse;
import software.amazon.awssdk.services.sns.model.DeleteTopicRequest;
import software.amazon.awssdk.services.sns.model.ListTopicsRequest;
import software.amazon.awssdk.services.sns.model.ListTopicsResponse;
import software.amazon.awssdk.services.sns.model.PublishRequest;
import software.amazon.awssdk.services.sns.model.SnsException;
import software.amazon.awssdk.services.sns.model.SubscribeRequest;
import software.amazon.awssdk.services.sns.model.Topic;
import software.amazon.awssdk.services.sns.model.UnsubscribeRequest;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Implementation of the NotificationService interface using Amazon Simple Notification Service (SNS).
 * This service provides functionality to create, manage, and interact with SNS topics and subscriptions.
 * 
 * <p>The service supports the following operations:
 * <ul>
 *   <li>Creating and deleting topics</li>
 *   <li>Managing subscriptions (subscribe/unsubscribe)</li>
 *   <li>Publishing messages to topics</li>
 *   <li>Listing available topics</li>
 *   <li>Publishing events using an event publisher</li>
 * </ul>
 * 
 * <p>All operations are executed with proper error handling and logging.
 * 
 * @throws IllegalArgumentException if required parameters are null or empty
 * @throws CloudSdkException (or specific SNS exceptions) for AWS service related errors
 * 
 * @see NotificationService
 * @see SnsClient
 * @see SnsEventPublisher
 */
@Slf4j
public class SnsService implements NotificationService {

    private final SnsClient snsClient;
    private final SnsEventPublisher eventPublisher;

    /**
     * Constructs an SNS service with the specified SNS client and topic ARN.
     * 
     * @param snsClient The AWS SNS client to be used for publishing messages. Must not be null.
     * @param topicArn The ARN (Amazon Resource Name) of the SNS topic to publish to
     * @throws IllegalArgumentException if snsClient is null
     */
    public SnsService(SnsClient snsClient, String topicArn) {
        if (snsClient == null) {
            throw new IllegalArgumentException("SnsClient must not be null");
        }
        this.snsClient = snsClient;
        this.eventPublisher = new SnsEventPublisher(topicArn, snsClient);
    }

    /**
     * Creates a new SNS topic with the specified name.
     *
     * @param topicName The name of the topic to create. Must not be null.
     * @return The ARN (Amazon Resource Name) of the created topic
     * @throws IllegalArgumentException if topicName is null
     * @throws SnsServiceException if topic creation fails due to SNS service issues
     * @throws ResourceAlreadyExistsException if a topic with the same name already exists
     * @throws InvalidParameterException if the topic name is invalid
     */
    @Override
    public String createTopic(String topicName) {
        validateNotNull(topicName, "Topic name");
        try {
            CreateTopicRequest request = CreateTopicRequest.builder()
                    .name(topicName)
                    .build();
            CreateTopicResponse response = snsClient.createTopic(request);
            log.info("Created topic: {}", response.topicArn());
            return response.topicArn();
        } catch (SnsException e) {
            log.error("Failed to create topic: {}", topicName, e);
            throw SnsExceptionHandler.handleSnsException(e);
        }
    }

    /**
     * Subscribes an endpoint to an SNS topic.
     * 
     * @param topicArn The ARN (Amazon Resource Name) of the topic to subscribe to
     * @param protocol The protocol to use for the subscription (e.g., "http", "https", "email", "sms", etc.)
     * @param endpoint The endpoint that will receive notifications (URL, email address, phone number, etc.)
     * @throws IllegalArgumentException if any of the required parameters are invalid
     * @throws SnsException if there is an error with the SNS service
     */
    @Override
    public void subscribe(String topicArn, String protocol, String endpoint) {
        validateSubscriptionParams(topicArn, protocol, endpoint);
        
        try {
            SubscribeRequest request = SubscribeRequest.builder()
                    .topicArn(topicArn)
                    .protocol(protocol)
                    .endpoint(endpoint)
                    .build();
            snsClient.subscribe(request);
            log.info("Subscribed to topic: {}", topicArn);
        } catch (SnsException e) {
            log.error("Failed to subscribe to topic: {}", topicArn, e);
            throw SnsExceptionHandler.handleSnsException(e);
        }
    }

    /**
     * Publishes a message to the specified SNS topic.
     *
     * @param topicArn The ARN (Amazon Resource Name) of the SNS topic to publish to
     * @param message The message content to be published
     * @throws IllegalArgumentException if topicArn or message is null
     * @throws SnsException if there is an error publishing to SNS, which will be handled and rethrown
     */
    @Override
    public void publish(String topicArn, String message) {
        validateNotNull(topicArn, "Topic ARN");
        validateNotNull(message, "Message");
        
        try {
            PublishRequest request = PublishRequest.builder()
                    .topicArn(topicArn)
                    .message(message)
                    .build();
            snsClient.publish(request);
            log.info("Published message to topic: {}", topicArn);
        } catch (SnsException e) {
            log.error("Failed to publish message to topic: {}", topicArn, e);
            throw SnsExceptionHandler.handleSnsException(e);
        }
    }

    /**
     * Unsubscribes from an SNS topic using the provided subscription ARN.
     * 
     * @param subscriptionArn The ARN (Amazon Resource Name) of the subscription to unsubscribe from
     * @throws IllegalArgumentException if the subscription ARN is null
     * @throws SnsServiceException if there is an error unsubscribing from the SNS topic
     */
    @Override
    public void unsubscribe(String subscriptionArn) {
        validateNotNull(subscriptionArn, "Subscription ARN");
        try {
            UnsubscribeRequest request = UnsubscribeRequest.builder()
                    .subscriptionArn(subscriptionArn)
                    .build();
            snsClient.unsubscribe(request);
            log.info("Unsubscribed: {}", subscriptionArn);
        } catch (SnsException e) {
            log.error("Failed to unsubscribe: {}", subscriptionArn, e);
            throw SnsExceptionHandler.handleSnsException(e);
        }
    }

    /**
     * Deletes an SNS topic using the specified topic ARN.
     *
     * @param topicArn The ARN (Amazon Resource Name) of the topic to be deleted
     * @throws IllegalArgumentException if topicArn is null
     * @throws SnsException if AWS SNS service returns an error during topic deletion
     */
    @Override
    public void deleteTopic(String topicArn) {
        validateNotNull(topicArn, "Topic ARN");
        try {
            DeleteTopicRequest request = DeleteTopicRequest.builder()
                    .topicArn(topicArn)
                    .build();
            snsClient.deleteTopic(request);
            log.info("Deleted topic: {}", topicArn);
        } catch (SnsException e) {
            log.error("Failed to delete topic: {}", topicArn, e);
            throw SnsExceptionHandler.handleSnsException(e);
        }
    }

    /**
     * Retrieves a list of all SNS topics ARNs in the configured AWS account.
     * 
     * @return List of String containing the ARNs of all SNS topics
     * @throws CloudSdkException if there is an error while listing the topics
     */
    @Override
    public List<String> listTopics() {
        try {
            ListTopicsRequest request = ListTopicsRequest.builder().build();
            ListTopicsResponse response = snsClient.listTopics(request);
            List<String> topics = response.topics().stream()
                    .map(Topic::topicArn)
                    .collect(Collectors.toList());
            log.info("Listed {} topics", topics.size());
            return topics;
        } catch (SnsException e) {
            log.error("Failed to list topics", e);
            throw SnsExceptionHandler.handleSnsException(e);
        }
    }

    /**
     * Validates that a given string value is not null or empty.
     *
     * @param value     The string value to validate
     * @param fieldName The name of the field being validated (used in error message)
     * @throws IllegalArgumentException if the value is null or empty
     */
    private void validateNotNull(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " must not be null or empty");
        }
    }

    /**
     * Validates the parameters required for SNS subscription.
     * 
     * @param topicArn The Amazon Resource Name (ARN) of the topic to subscribe to
     * @param protocol The protocol to use for the subscription (e.g., HTTP, HTTPS, email, etc.)
     * @param endpoint The endpoint that will receive notifications (URL, email address, etc.)
     * @throws IllegalArgumentException if any of the parameters is null
     */
    private void validateSubscriptionParams(String topicArn, String protocol, String endpoint) {
        validateNotNull(topicArn, "Topic ARN");
        validateNotNull(protocol, "Protocol");
        validateNotNull(endpoint, "Endpoint");
    }

    /**
     * @param events
     */
    /**
     * Publishes a list of events using the event publisher.
     * 
     * @param events The list of events to be published
     * @throws IllegalArgumentException if events list is null
     */
    @Override
    public void publishEvent(List<Event> events) {
        eventPublisher.publishEvent(events);
    }
}