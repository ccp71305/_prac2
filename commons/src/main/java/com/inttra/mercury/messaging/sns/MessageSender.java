package com.inttra.mercury.messaging.sns;

@FunctionalInterface
public interface MessageSender {
    /**
     * Sends a message using a messaging subsystem like SQS or SNS
     *
     * @param target target queue URL or topic ARN
     * @param content the serialized content to be send, usually in the form of JSON
     */
    void sendMessage(String target, String content);
}