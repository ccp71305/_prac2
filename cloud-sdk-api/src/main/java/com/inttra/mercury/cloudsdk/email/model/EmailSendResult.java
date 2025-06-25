package com.inttra.mercury.cloudsdk.email.model;

import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.Value;

@Builder
@Value
public class EmailSendResult {

    private String messageId;

    private String emailAddress;

    private Exception exception;

    private EmailRequest emailRequest;
    
    // Add public constructor for tests
    public EmailSendResult(String messageId, String emailAddress, Exception exception, EmailRequest emailRequest) {
        this.messageId = messageId;
        this.emailAddress = emailAddress;
        this.exception = exception;
        this.emailRequest = emailRequest;
    }
} 