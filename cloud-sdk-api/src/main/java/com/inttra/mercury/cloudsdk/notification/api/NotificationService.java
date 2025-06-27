package com.inttra.mercury.cloudsdk.notification.api;

import com.inttra.mercury.cloudsdk.notification.workflow.EventPublisher;

import java.util.List;

/**
 * Abstracts methods to interact with a Notification Service 
 * (e.g., creating topics, subscribing, publishing)
 */
/**
 * Service interface for managing notification topics and subscriptions.
 * <p>
 * Provides methods to create, delete, and list notification topics, as well as to manage
 * subscriptions and publish messages to topics. Extends {@link EventPublisher} to support
 * event-driven notification mechanisms.
 * </p>
 *
 * <ul>
 *   <li>{@link #createTopic(String)} - Creates a new notification topic.</li>
 *   <li>{@link #subscribe(String, String, String)} - Subscribes an endpoint to a topic using a specified protocol.</li>
 *   <li>{@link #publish(String, String)} - Publishes a message to a topic.</li>
 *   <li>{@link #unsubscribe(String)} - Removes a subscription from a topic.</li>
 *   <li>{@link #deleteTopic(String)} - Deletes an existing notification topic.</li>
 *   <li>{@link #listTopics()} - Retrieves a list of all topic ARNs.</li>
 * </ul>
 */
public interface NotificationService extends EventPublisher {
    String createTopic(String topicName);
    void subscribe(String topicArn, String protocol, String endpoint);
    void publish(String topicArn, String message);
    void unsubscribe(String subscriptionArn);
    void deleteTopic(String topicArn);
    List<String> listTopics();
}
