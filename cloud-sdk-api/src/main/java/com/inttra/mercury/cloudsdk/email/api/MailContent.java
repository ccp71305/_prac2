package com.inttra.mercury.cloudsdk.email.api;
import java.util.List;

/**
 * Abstraction for email content, including subject, body (both HTML and plain text), and attachments
 */
public interface MailContent {
    String getSubject();
    String getHtmlBody();
    String getTextBody();
    List<Attachment> getAttachments();
    
    interface Attachment {
        String getFilename();
        byte[] getContent();
        String getContentType();
    }
}
