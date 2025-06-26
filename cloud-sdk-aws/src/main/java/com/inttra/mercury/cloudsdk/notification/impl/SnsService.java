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

@Slf4j
public class SnsService implements NotificationService {
    
    private final SnsClient snsClient;
    private final SnsEventPublisher eventPublisher;
    
    public SnsService(SnsClient snsClient, String topicArn) {
        if (snsClient == null) {
            throw new IllegalArgumentException("SnsClient must not be null");
        }
        this.snsClient = snsClient;
        this.eventPublisher = new SnsEventPublisher( topicArn, this);
    }
    
    @Override
    public String createTopic(String topicName) {
        if (topicName == null || topicName.trim().isEmpty()) {
            throw new IllegalArgumentException("Topic name must not be null");
        }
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
    
    @Override
    public void subscribe(String topicArn, String protocol, String endpoint) {
        if (topicArn == null) {
            throw new IllegalArgumentException("Topic ARN must not be null");
        }
        if (protocol == null) {
            throw new IllegalArgumentException("Protocol must not be null");
        }
        if (endpoint == null) {
            throw new IllegalArgumentException("Endpoint must not be null");
        }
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
    
    @Override
    public void publish(String topicArn, String message) {
        if (topicArn == null) {
            throw new IllegalArgumentException("Topic ARN must not be null");
        }
        if (message == null) {
            throw new IllegalArgumentException("Message must not be null");
        }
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
    
    @Override
    public void unsubscribe(String subscriptionArn) {
        if (subscriptionArn == null) {
            throw new IllegalArgumentException("Subscription ARN must not be null");
        }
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
    
    @Override
    public void deleteTopic(String topicArn) {
        if (topicArn == null) {
            throw new IllegalArgumentException("Topic ARN must not be null");
        }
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
     * @param events 
     */
    @Override
    public void publishEvent(List<Event> events) {
        eventPublisher.publishEvent(events);
    }
}