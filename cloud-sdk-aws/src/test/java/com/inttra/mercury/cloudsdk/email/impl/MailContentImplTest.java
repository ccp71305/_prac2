package com.inttra.mercury.cloudsdk.email.impl;

import com.inttra.mercury.cloudsdk.email.api.MailContent;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MailContentImplTest {
    
    @Test
    void shouldBuildMailContentWithAllFields() {
        // given
        String subject = "Test Subject";
        String htmlBody = "<p>HTML Content</p>";
        String textBody = "Text Content";
        List<MailContent.Attachment> attachments = Arrays.asList(
            createAttachment("file1.txt", "text/plain"),
            createAttachment("file2.pdf", "application/pdf")
        );
        
        // when
        MailContentImpl mailContent = MailContentImpl.builder()
            .subject(subject)
            .htmlBody(htmlBody)
            .textBody(textBody)
            .attachments(attachments)
            .build();
        
        // then
        assertThat(mailContent.getSubject()).isEqualTo(subject);
        assertThat(mailContent.getHtmlBody()).isEqualTo(htmlBody);
        assertThat(mailContent.getTextBody()).isEqualTo(textBody);
        assertThat(mailContent.getAttachments()).isEqualTo(attachments);
        assertThat(mailContent.getAttachments()).hasSize(2);
    }
    
    @Test
    void shouldInitializeEmptyAttachmentsListByDefault() {
        // when
        MailContentImpl mailContent = MailContentImpl.builder()
            .subject("Test")
            .build();
        
        // then
        assertThat(mailContent.getAttachments()).isNotNull();
        assertThat(mailContent.getAttachments()).isEmpty();
    }
    
    @Test
    void shouldAllowSettingValuesAfterCreation() {
        // given
        MailContentImpl mailContent = MailContentImpl.builder().build();
        String subject = "Updated Subject";
        
        // when
        mailContent.setSubject(subject);
        
        // then
        assertThat(mailContent.getSubject()).isEqualTo(subject);
    }
    
    @Test
    void shouldCreateAttachment() {
        // given
        String filename = "document.pdf";
        byte[] content = "PDF content".getBytes();
        String contentType = "application/pdf";
        
        // when
        MailContentImpl.AttachmentImpl attachment = MailContentImpl.AttachmentImpl.builder()
            .filename(filename)
            .content(content)
            .contentType(contentType)
            .build();
        
        // then
        assertThat(attachment.getFilename()).isEqualTo(filename);
        assertThat(attachment.getContent()).isEqualTo(content);
        assertThat(attachment.getContentType()).isEqualTo(contentType);
    }
    
    @Test
    void shouldEqualWhenSameContent() {
        // given
        MailContentImpl mailContent1 = createSampleMailContent();
        MailContentImpl mailContent2 = createSampleMailContent();
        
        // then
        assertThat(mailContent1).isEqualTo(mailContent2);
        assertThat(mailContent1.hashCode()).isEqualTo(mailContent2.hashCode());
    }
    
    private MailContentImpl createSampleMailContent() {
        return MailContentImpl.builder()
            .subject("Test Subject")
            .htmlBody("<p>Test</p>")
            .textBody("Test")
            .build();
    }
    
    private MailContentImpl.AttachmentImpl createAttachment(String filename, String contentType) {
        return MailContentImpl.AttachmentImpl.builder()
            .filename(filename)
            .content(("Content for " + filename).getBytes())
            .contentType(contentType)
            .build();
    }
}
