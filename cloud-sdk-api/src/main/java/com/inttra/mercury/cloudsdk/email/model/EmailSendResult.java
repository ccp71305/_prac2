package com.inttra.mercury.cloudsdk.email.model;

import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.Value;

@Builder
@Value
@Data
@Getter
@Setter
public class EmailSendResult {

    private String messageId;

    private String emailAddress;

    private Exception exception;

    private EmailRequest emailRequest;
} 