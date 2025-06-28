package com.inttra.mercury.cloudsdk.aws.module;

import com.amazonaws.services.sqs.model.SendMessageRequest;

public interface SQSWriter {
    public static String WRITER_NAME = "amazonSQSWriter";
    public void sendMessage(String queueUrl, String content);
    public void sendMessage(SendMessageRequest messageRequest);
    public void deleteMessage(String queueUrl, String messageReceiptHandle);
}
