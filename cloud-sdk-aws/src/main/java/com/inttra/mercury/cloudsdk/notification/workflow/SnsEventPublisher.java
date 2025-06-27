package com.inttra.mercury.cloudsdk.notification.workflow;

import com.inttra.mercury.cloudsdk.notification.util.JsonSupport;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;

import java.util.List;

/**
 * A publisher class responsible for sending events to Amazon SNS (Simple Notification Service).
 * This class handles the publication of events to a specified SNS topic.
 */
@Slf4j
/**
 * Constructs a new SNS event publisher.
 *
 * @param topicArn The ARN (Amazon Resource Name) of the SNS topic where events will be published
 * @param snsClient The AWS SNS client used for interacting with the SNS service
 */
/**
 * Publishes a list of events to the configured SNS topic.
 * The events are converted to JSON format before publishing.
 *
 * @param events The list of events to be published to SNS
 * @throws IllegalArgumentException if the events list is null
 */
public class SnsEventPublisher {
    
    private final String topicArn;
    private final SnsClient snsClient;
    
    public SnsEventPublisher(String topicArn, SnsClient snsClient) {
        this.topicArn = topicArn;
        this.snsClient = snsClient;
    }
    
    /**
     * Publishes a list of events to an Amazon SNS topic.
     * 
     * @param events The list of events to be published. Must not be null.
     * @throws IllegalArgumentException if the events list is null
     * 
     * This method attempts to:
     * 1. Convert the events list to JSON string format
     * 2. Create an SNS publish request with the configured topic ARN
     * 3. Publish the message to SNS
     * 
     * If any exception occurs during publishing, it will be logged as an error
     * without rethrowing.
     */
    public void publishEvent(List<Event> events) {
        if (events == null) {
            throw new IllegalArgumentException("Events list must not be null");
        }
        try {
            PublishRequest request = PublishRequest.builder()
                .topicArn(topicArn)
                .message(JsonSupport.toJsonString(events))
                .build();
            snsClient.publish(request);
           
        } catch (Exception ex) {
            log.error("SNS_Failed_AFTER_RETRY :" + JsonSupport.toJsonString(events), ex);
        }
    }
}
