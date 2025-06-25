package com.inttra.mercury.cloudsdk.notification.api;

import com.inttra.mercury.cloudsdk.notification.workflow.EventPublisher;

import java.util.List;

/**
 * Abstracts methods to interact with a Notification Service 
 * (e.g., creating topics, subscribing, publishing)
 */
public interface NotificationService extends EventPublisher {
    String createTopic(String topicName);
    void subscribe(String topicArn, String protocol, String endpoint);
    void publish(String topicArn, String message);
    void unsubscribe(String subscriptionArn);
    void deleteTopic(String topicArn);
    List<String> listTopics();
}
