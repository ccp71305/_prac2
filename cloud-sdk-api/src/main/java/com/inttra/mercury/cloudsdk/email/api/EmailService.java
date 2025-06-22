package com.inttra.mercury.cloudsdk.email.api;

import com.inttra.mercury.cloudsdk.email.legacy.api.EmailResultCollector;
import com.inttra.mercury.cloudsdk.email.model.EmailSendResult;
import com.inttra.mercury.cloudsdk.email.model.RawEmailContent;

import java.util.List;
import java.util.Map;

/**
 * Defines the core operations for sending emails and managing SES resources. 
 * It abstracts the details of the underlying SDK calls
 */
public interface EmailService {
    // Basic email operations
    void sendEmail(String from, List<String> to, MailContent content);
    void sendEmail(String from, List<String> to, List<String> cc, List<String> bcc, MailContent content);
    void sendTemplatedEmail(String from, List<String> to, String templateName, Map<String, String> templateData);
    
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
