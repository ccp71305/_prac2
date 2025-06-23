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
    /**
     * Sends an email to a list of recipients.
     *
     * This method allows sending a basic email to multiple recipients. It requires the sender's
     * email address, a list of recipient email addresses, and the email content.
     *
     * @param from The sender's email address. Must not be null or empty.
     * @param to A list of recipient email addresses. Must not be null or empty.
     * @param content The content of the email, including subject and body. Must not be null.
     */
    void sendEmail(String from, List<String> to, MailContent content);
    
    /**
     * Sends an email to multiple recipients with optional CC and BCC addresses.
     *
     * This method allows sending an email to a list of recipients, with the option to include
     * CC (carbon copy) and BCC (blind carbon copy) addresses. It requires the sender's email address,
     * recipient email addresses, and the email content.
     *
     * @param from The sender's email address. Must not be null or empty.
     * @param to A list of recipient email addresses. Must not be null or empty.
     * @param cc A list of CC (carbon copy) email addresses. Can be null or empty.
     * @param bcc A list of BCC (blind carbon copy) email addresses. Can be null or empty.
     * @param content The content of the email, including subject and body. Must not be null.
     */
    void sendEmail(String from, List<String> to, List<String> cc, List<String> bcc, MailContent content);
    
    /**
     * Sends a templated email to multiple recipients.
     *
     * This method allows sending an email using a predefined template. It requires the sender's
     * email address, a list of recipient email addresses, the template name, and a map of template
     * data to populate the placeholders in the template.
     *
     * @param from The sender's email address. Must not be null or empty.
     * @param to A list of recipient email addresses. Must not be null or empty.
     * @param templateName The name of the email template to use. Must not be null or empty.
     * @param templateData A map of template data to populate the placeholders in the template. Can be null.
     */
    void sendTemplatedEmail(String from, List<String> to, String templateName, Map<String, String> templateData);
    
    /**
     * Sends a templated email to multiple recipients.
     * <p>
     * This method uses a predefined email template to send emails to a list of recipients.
     * It accepts the template name, recipient email addresses, and a map of variables to populate
     * the template. The method returns an `EmailResultCollector` containing the results of the
     * email send operation, including any failures.
     *
     * @param templateName The name of the email template to use. Must not be null or empty.
     * @param toEmails A list of recipient email addresses. Must not be null or empty.
     * @param vars A map of variables to populate the template. Can be null if no variables are needed.
     * @return An `EmailResultCollector` containing the results of the email send operation.
     */
    EmailResultCollector<EmailSendResult> sendTemplateEmail(String templateName,
                                                            List<String> toEmails,
                                                            Map<String, Object> vars
    );
}
