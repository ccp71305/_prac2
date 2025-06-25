package com.inttra.mercury.cloudsdk.notification.impl;

import com.inttra.mercury.cloudsdk.notification.api.NotificationService;
import com.inttra.mercury.cloudsdk.notification.exception.SnsExceptionHandler;
import com.inttra.mercury.cloudsdk.notification.workflow.Event;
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
 * Implements the interface using the AWS SDK
 */
public class SnsService implements NotificationService {
    private final SnsClient snsClient;
    
    public SnsService(SnsClient snsClient) {
        this.snsClient = snsClient;
    }
    
    @Override
    public String createTopic(String topicName) {
        try {
            CreateTopicRequest request = CreateTopicRequest.builder()
                .name(topicName)
                .build();
            CreateTopicResponse response = snsClient.createTopic(request);
            return response.topicArn();
        } catch (SnsException e) {
            throw new RuntimeException("Failed to create topic", e);
        }
    }
    
    @Override
    public void subscribe(String topicArn, String protocol, String endpoint) {
        try {
            SubscribeRequest request = SubscribeRequest.builder()
                .topicArn(topicArn)
                .protocol(protocol)
                .endpoint(endpoint)
                .build();
            snsClient.subscribe(request);
        } catch (SnsException e) {
            throw new RuntimeException("Failed to subscribe", e);
        }
    }
    
    @Override
    public void publish(String topicArn, String message) {
        try {
            PublishRequest request = PublishRequest.builder()
                .topicArn(topicArn)
                .message(message)
                .build();
            snsClient.publish(request);
        } catch (SnsException e) {
            SnsExceptionHandler.handleSnsException(e);
        }
    }
    
    @Override
    public void unsubscribe(String subscriptionArn) {
        try {
            UnsubscribeRequest request = UnsubscribeRequest.builder()
                .subscriptionArn(subscriptionArn)
                .build();
            snsClient.unsubscribe(request);
        } catch (SnsException e) {
            throw new RuntimeException("Failed to unsubscribe", e);
        }
    }
    
    @Override
    public void deleteTopic(String topicArn) {
        try {
            DeleteTopicRequest request = DeleteTopicRequest.builder()
                .topicArn(topicArn)
                .build();
            snsClient.deleteTopic(request);
        } catch (SnsException e) {
            throw new RuntimeException("Failed to delete topic", e);
        }
    }
    
    @Override
    public List<String> listTopics() {
        try {
            ListTopicsRequest request = ListTopicsRequest.builder().build();
            ListTopicsResponse response = snsClient.listTopics(request);
            return response.topics().stream()
                .map(Topic::topicArn)
                .collect(Collectors.toList());
        } catch (SnsException e) {
            throw new RuntimeException("Failed to list topics", e);
        }
    }
    
    @Override
    public void publishEvent(List<Event> events) {
        
    }
}

