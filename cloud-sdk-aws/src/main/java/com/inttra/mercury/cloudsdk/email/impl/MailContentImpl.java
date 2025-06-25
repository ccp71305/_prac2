package com.inttra.mercury.cloudsdk.email.impl;

import com.inttra.mercury.cloudsdk.email.api.MailContent;
import lombok.Builder;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * Implementation of the {@link MailContent} interface.
 *
 * <p>This class represents the content of an email, including subject, body (HTML and text),
 * and attachments. It uses the builder pattern for easy construction and provides
 * a nested static class for handling attachments.</p>
 *
 * <p>Key features:</p>
 * <ul>
 *   <li>Supports both HTML and plain text email bodies.</li>
 *   <li>Allows adding multiple attachments to the email.</li>
 *   <li>Provides a nested static class {@link AttachmentImpl} for managing attachment details.</li>
 * </ul>
 *
 * <p>Usage:</p>
 * <pre>
 * MailContentImpl mailContent = MailContentImpl.builder()
 *     .subject("Subject")
 *     .htmlBody("<h1>Hello</h1>")
 *     .textBody("Hello")
 *     .attachments(List.of(
 *         MailContentImpl.AttachmentImpl.builder()
 *             .filename("file.txt")
 *             .content(new byte[]{})
 *             .contentType("text/plain")
 *             .build()
 *     ))
 *     .build();
 * </pre>
 */
@Data
@Builder
public class MailContentImpl implements MailContent {
    private String subject;
    private String htmlBody;
    private String textBody;
    
    
    @Builder.Default
    private List<Attachment> attachments = new ArrayList<>();
    
    @Data
    @Builder
    public static class AttachmentImpl implements MailContent.Attachment {
        private String filename;
        private byte[] content;
        private String contentType;
    }
}
