package com.inttra.mercury.cloudsdk.aws.module;

import com.amazonaws.services.sqs.model.Message;
import com.amazonaws.services.sqs.model.ReceiveMessageRequest;

import java.util.List;


public interface SQSReader {
    public static String READER_NAME = "amazonSQSReader";
    public List<Message> receiveMessage(ReceiveMessageRequest receiveRequest);
    public List<Message> receiveMessage(String target, int maxMessages, int waitInSeconds);
}
