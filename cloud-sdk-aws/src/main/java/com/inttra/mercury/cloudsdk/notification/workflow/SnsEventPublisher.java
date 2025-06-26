package com.inttra.mercury.cloudsdk.notification.workflow;

import com.inttra.mercury.cloudsdk.notification.api.NotificationService;
import com.inttra.mercury.cloudsdk.notification.util.JsonSupport;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

@Slf4j
public class SnsEventPublisher {
    
    private final String topicArn;
    private final NotificationService messageSender;
    
    public SnsEventPublisher(String topicArn, NotificationService service) {
        this.topicArn = topicArn;
        this.messageSender = service;
    }
    
    public void publishEvent(List<Event> events) {
        if (events == null) {
            throw new IllegalArgumentException("Events list must not be null");
        }
        try {
            messageSender.publish(topicArn, JsonSupport.toJsonString(events));
        } catch (Exception ex) {
            log.error("SNS_Failed_AFTER_RETRY :" + JsonSupport.toJsonString(events), ex);
        }
    }
}
