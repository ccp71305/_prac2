package com.inttra.mercury.email.model;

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

    private EmailContent emailContent;

    public boolean emailSentSuccessfully() {
        return exception == null;
    }
}