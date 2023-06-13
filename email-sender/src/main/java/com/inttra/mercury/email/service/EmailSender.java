package com.inttra.mercury.email.service;

import com.google.inject.Inject;
import com.inttra.mercury.email.constants.EmailContants;
import com.inttra.mercury.email.exceptions.SendEmailException;
import com.inttra.mercury.email.model.EmailSendResult;
import com.inttra.mercury.email.module.EmailSenderConfig;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;

@Slf4j
public class EmailSender {

    private TemplateEmailSender templateEmailSender;

    private EmailSenderConfig emailSenderConfig;

    @Inject
    public EmailSender(TemplateEmailSender templateEmailSender, EmailSenderConfig emailSenderConfig) {
        this.templateEmailSender = templateEmailSender;
        this.emailSenderConfig = emailSenderConfig;
    }

    public void sendEmail(Map<String, Object> emailVars, String templateName, List<String> emailAddress) {
        emailVars.put(EmailContants.SOURCE_EMAIL, this.emailSenderConfig.getSourceEmail());
        EmailResultCollector<EmailSendResult> resultCollector = templateEmailSender.sendTemplateEmail(templateName,
                emailAddress, emailVars);
        if(resultCollector != null && resultCollector.getFailedEmailList() != null && !resultCollector.getFailedEmailList().isEmpty()) {
            throw new SendEmailException(String.format("Error while welcome sending email to %s : %s", resultCollector.getFailedEmailListAsString(),
                    resultCollector.getFailedEmailList().get(0).getException().getMessage()));
        }
    }






}
