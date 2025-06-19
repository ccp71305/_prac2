package com.inttra.mercury.cloudsdk.email.impl;

import com.inttra.mercury.cloudsdk.email.api.MailContent;
import lombok.Builder;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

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
