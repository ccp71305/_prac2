package com.inttra.mercury.email.module;

import lombok.Data;

import java.util.List;

@Data
public class EmailSenderConfig {

    private String sourceEmail;
    private List<String> internalEmails;

}
