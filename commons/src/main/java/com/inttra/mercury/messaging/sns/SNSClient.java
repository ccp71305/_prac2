package com.inttra.mercury.messaging.sns;

import com.amazonaws.SdkClientException;
import com.amazonaws.services.sns.AmazonSNS;
import com.amazonaws.services.sns.model.PublishRequest;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
public class SNSClient implements MessageSender {

    private final AmazonSNS amazonSNS;

    @Inject
    public SNSClient(AmazonSNS amazonSNS) {
        this.amazonSNS = amazonSNS;
    }

    @Override
    public void sendMessage(String target, String content) {
        try {
            PublishRequest publishRequest = new PublishRequest();
            publishRequest.setTopicArn(target);
            publishRequest.setMessage(content);
            amazonSNS.publish(publishRequest);
        } catch (SdkClientException ex) {
            throw new RuntimeException(ex);
        }
    }
}

