package com.inttra.mercury.messaging.sqs;

import com.amazonaws.services.sqs.AmazonSQS;
import com.amazonaws.services.sqs.model.DeleteMessageRequest;
import com.amazonaws.services.sqs.model.Message;
import com.amazonaws.services.sqs.model.MessageAttributeValue;
import com.amazonaws.services.sqs.model.QueueAttributeName;
import com.amazonaws.services.sqs.model.ReceiveMessageRequest;
import com.amazonaws.services.sqs.model.ReceiveMessageResult;
import com.amazonaws.services.sqs.model.SendMessageRequest;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import lombok.extern.slf4j.Slf4j;

import java.util.Collections;
import java.util.List;

@Slf4j
@Singleton
public class SQSClient implements SQSReader, SQSWriter {
    public static final String FAILED_ATTEMPTS = "failedAttempts";
    public static final String STRING_DATA_TYPE = "String";
    private final AmazonSQS readerClient;
    private final AmazonSQS writerClient;

    @Inject
    public SQSClient(@Named(READER_NAME) AmazonSQS readerClient,
                     @Named(WRITER_NAME) AmazonSQS writerClient) {
        this.readerClient = readerClient;
        this.writerClient = writerClient;
    }

    @Override
    public List<Message> receiveMessage(String target, int maxMessages, int waitInSeconds) {
        return receiveMessage(new ReceiveMessageRequest()
                .withQueueUrl(target)
                .withMaxNumberOfMessages(maxMessages)
                .withWaitTimeSeconds(waitInSeconds));
    }

    @Override
    public List<Message> receiveMessage(ReceiveMessageRequest receiveRequest) {
        ReceiveMessageRequest request = receiveRequest
                .withMessageAttributeNames(FAILED_ATTEMPTS)
                .withAttributeNames(QueueAttributeName.All);
        ReceiveMessageResult receiveMessageResult = readerClient.receiveMessage(request);
        return (receiveMessageResult == null || receiveMessageResult.getMessages() == null)
                ? Collections.emptyList()
                : receiveMessageResult.getMessages();
    }

    @Override
    public void sendMessage(String target, String content) {
        SendMessageRequest messageRequest = new SendMessageRequest();
        messageRequest.setQueueUrl(target);
        messageRequest.setMessageBody(content);
        sendMessage(messageRequest);
    }

    public void sendMessage(String target, String content, int delay) {
        SendMessageRequest messageRequest = new SendMessageRequest();
        messageRequest.setQueueUrl(target);
        messageRequest.setMessageBody(content);
        messageRequest.setDelaySeconds(delay);
        sendMessage(messageRequest);
    }

    public void sendMessage(String target, String content, int delay, int failedAttempts) {
        SendMessageRequest messageRequest = new SendMessageRequest();
        messageRequest.setQueueUrl(target);
        messageRequest.setMessageBody(content);
        messageRequest.setDelaySeconds(delay);

        MessageAttributeValue attribute = new MessageAttributeValue()
                .withDataType(STRING_DATA_TYPE)
                .withStringValue(String.valueOf(failedAttempts));

        messageRequest.addMessageAttributesEntry(FAILED_ATTEMPTS, attribute);
        sendMessage(messageRequest);
    }

    @Override
    public void sendMessage(SendMessageRequest messageRequest) {
        writerClient.sendMessage(messageRequest);
    }

    @Override
    public void deleteMessage(String queueUrl, String messageReceiptHandle) {
        writerClient.deleteMessage(new DeleteMessageRequest(queueUrl, messageReceiptHandle));
    }

}

