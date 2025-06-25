package com.inttra.mercury.cloudsdk.notification;

import com.inttra.mercury.cloudsdk.notification.factory.SnsClientFactory;
import com.inttra.mercury.cloudsdk.notification.impl.SnsService;
import software.amazon.awssdk.services.sns.SnsClient;

public class NotificationMain {
    public static void main(String[] args) {
        SnsClient snsClient = SnsClientFactory.createSnsClient();
        SnsService snsService = new SnsService(snsClient);
        
        String topicArn = snsService.createTopic("myTopic");
        snsService.subscribe(topicArn, "email", "arijit@e2open.com");
        snsService.publish(topicArn, "AWS SDK 2.x rocks !");
        snsService.unsubscribe("subscriptionArn");
        snsService.deleteTopic(topicArn);
        
        snsClient.close();
    }
}
