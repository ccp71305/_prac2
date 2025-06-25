package com.inttra.mercury.cloudsdk.email.legacy.api;

import com.inttra.mercury.cloudsdk.email.model.EmailSendResult;

import java.util.List;
import java.util.Map;

public interface TemplateEmailSender {

    /**
     * Simple email sender
     */
    EmailSendResult sendTemplateEmail(String templateName,
                                      String toEmail,
                                      String toName,
                                      Map<String, Object> vars);

    /**
     * Raw & Bulk Email Sender
     * sends emails to multiple recipients
     * Each send returns <code>EmailSendResult</code> capturing the send result
     * Hence the return type is a collector of <code>EmailSendResult</code>
     * Clients can get list of Failed Emails as a string by calling
     * <code>getFailedEmailListAsString</code> on <code>EmailResultCollector</code>
     */
    EmailResultCollector<EmailSendResult> sendTemplateEmail(String templateName,
                                                            List<String> toEmails,
                                                            Map<String, Object> vars
                           );
}

