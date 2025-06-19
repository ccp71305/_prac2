package com.inttra.mercury.cloudsdk.email.api;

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
    void sendRawEmail(String from, List<String> to, RawEmailContent rawContent);
    
}
