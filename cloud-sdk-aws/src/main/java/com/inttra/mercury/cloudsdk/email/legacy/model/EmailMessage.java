package com.inttra.mercury.cloudsdk.email.legacy.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Deprecated(since = "2.0.0", forRemoval = true)
public class EmailMessage {

    protected String[] toEmail;
    protected String source; // Example: Sender Name <sender@example.com>
    protected String subject;
    protected String contentHtml;
    protected String contentText;
    protected String replyToAddress;  // In case if the reply to email address is other than sender address

    // Constructor for backward compatibility (without replyToAddress)
    public EmailMessage(String[] toEmail, String source, String subject, String contentHtml, String contentText) {
        this.toEmail = toEmail;
        this.source = source;
        this.subject = subject;
        this.contentHtml = contentHtml;
        this.contentText = contentText;
        this.replyToAddress = null;
    }
}
