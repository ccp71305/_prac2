package com.inttra.mercury.cloudsdk.email.utils;

import com.inttra.mercury.cloudsdk.email.model.EmailRequest;
import com.inttra.mercury.cloudsdk.email.constants.EmailContants;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import javax.mail.Address;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;
import javax.mail.internet.MimeBodyPart;
import javax.mail.BodyPart;
import java.util.*;
import static org.assertj.core.api.Assertions.*;

class EmailMimeUtilsTest {
    
    @ParameterizedTest
    @MethodSource("mimeMessageConfigurations")
    void createMimeMessage_shouldHandleConfigurationsCorrectly(Map<String, Object> vars, boolean expectRemoveNestedTags, String expectedReplyTo) throws Exception {
        EmailRequest request = new EmailRequest();
        request.setSource("from@example.com");
        request.setSubject("Test Subject");
        request.setContentText("Plain text");
        request.setContentHtml("<b>HTML Content</b>");
        
        if (expectedReplyTo != null) {
            vars.put(EmailContants.REPLY_TO_ADDRESS, expectedReplyTo);
        }
        
        MimeMessage message = EmailMimeUtils.createMimeMessage(request, vars);
        
        // Assert sender and subject
        assertThat(message.getFrom()[0].toString()).isEqualTo("from@example.com");
        assertThat(message.getSubject()).isEqualTo("Test Subject");
        
        // Assert reply-to
        if (expectedReplyTo != null) {
            assertThat(message.getReplyTo()[0].toString()).isEqualTo(expectedReplyTo);
        } else {
            Address[] replyTo = message.getReplyTo();
            if (replyTo == null || replyTo.length == 0) {
                // OK: reply-to is not set
            } else {
                assertThat(replyTo[0].toString()).isEqualTo("from@example.com");
            }
        }
        
        // Assert content type and structure
        assertThat(message.getContentType()).contains("multipart/mixed");
        MimeMultipart mixed = (MimeMultipart) message.getContent();
        if (expectRemoveNestedTags) {
            // Should have two parts: text and HTML attachment
            assertThat(mixed.getCount()).isEqualTo(2);
            
            BodyPart textPart = mixed.getBodyPart(0);
            assertThat(textPart.getContentType()).contains("text/plain");
            assertThat(textPart.getContent()).isEqualTo("Plain text");
            
            BodyPart htmlAttachment = mixed.getBodyPart(1);
            assertThat(htmlAttachment.getContentType()).contains("text/html");
            assertThat(htmlAttachment.getFileName()).startsWith("INTTRA_BKG_");
            assertThat(htmlAttachment.getDisposition()).isEqualTo(BodyPart.ATTACHMENT);
            assertThat(htmlAttachment.getContent()).isEqualTo("<b>HTML Content</b>");
        } else {
            // Should have one part: a wrapper with multipart/alternative
            assertThat(mixed.getCount()).isEqualTo(1);
            MimeBodyPart wrap = (MimeBodyPart) mixed.getBodyPart(0);
            MimeMultipart alternative = (MimeMultipart) wrap.getContent();
            
            // Should have at least text and HTML parts
            assertThat(alternative.getCount()).isGreaterThanOrEqualTo(2);
            
            BodyPart textPart = alternative.getBodyPart(0);
            assertThat(textPart.getContentType()).contains("text/plain");
            assertThat(textPart.getContent()).isEqualTo("Plain text");
            
            BodyPart htmlPart = alternative.getBodyPart(1);
            assertThat(htmlPart.getContentType()).contains("text/html");
            assertThat(htmlPart.getContent()).isEqualTo("<b>HTML Content</b>");
            
            // If IsIncludeHTMLAttachment is true, check for attachment
            Boolean isIncludeHTMLAttachment = (Boolean) vars.getOrDefault("IsIncludeHTMLAttachment", false);
            if (isIncludeHTMLAttachment) {
                assertThat(alternative.getCount()).isGreaterThanOrEqualTo(3);
                BodyPart htmlAttachment = alternative.getBodyPart(2);
                assertThat(htmlAttachment.getFileName()).startsWith("INTTRA_BKG_");
                assertThat(htmlAttachment.getContentType()).contains("text/html");
            }
        }
    }
    
    static List<Object[]> mimeMessageConfigurations() {
        return List.of(
            new Object[] { new HashMap<>(Map.of("removeNestedEmailTag", true, "IsIncludeHTMLAttachment", true, "InttraReference", "12345")), true, "reply@example.com" },
            new Object[] { new HashMap<>(Map.of("removeNestedEmailTag", false, "IsIncludeHTMLAttachment", true, "InttraReference", "12345")), false, null },
            new Object[] { new HashMap<>(Map.of("removeNestedEmailTag", true, "IsIncludeHTMLAttachment", false)), false, null },
            new Object[] { new HashMap<>(), false, null }
        );
    }
    
    
    @ParameterizedTest
    @MethodSource("mimeMessageEdgeCases")
    void createMimeMessage_edgeCases(
        String testCase,
        EmailRequest request,
        Map<String, Object> vars,
        int expectedMixedCount,
        int expectedAlternativeCount,
        boolean expectHtmlAttachment,
        boolean expectOtherAttachment,
        String expectedReplyTo,
        String expectedPlaceholder
    ) throws Exception {
        MimeMessage message = EmailMimeUtils.createMimeMessage(request, vars);
        
        // Assert sender and subject
        assertThat(message.getFrom()[0].toString()).isEqualTo(request.getSource());
        assertThat(message.getSubject()).isEqualTo(request.getSubject());
        
        // Assert reply-to
        if (expectedReplyTo != null) {
            assertThat(message.getReplyTo()[0].toString()).isEqualTo(expectedReplyTo);
        } else {
            Address[] replyTo = message.getReplyTo();
            if (replyTo == null || replyTo.length == 0) {
                // OK: reply-to is not set
            } else {
                assertThat(replyTo[0].toString()).isEqualTo(request.getSource());
            }
        }
        
        // Assert content type and structure
        assertThat(message.getContentType()).contains("multipart/mixed");
        MimeMultipart mixed = (MimeMultipart) message.getContent();
        assertThat(mixed.getCount()).isEqualTo(expectedMixedCount);
        
        if (expectedMixedCount == 0) {
            // No content
            return;
        }
        
        MimeBodyPart wrap = (MimeBodyPart) mixed.getBodyPart(0);
        MimeMultipart alternative = (MimeMultipart) wrap.getContent();
        assertThat(alternative.getCount()).isEqualTo(expectedAlternativeCount);
        
        int idx = 0;
        if (request.getContentText() != null) {
            BodyPart textPart = alternative.getBodyPart(idx++);
            assertThat(textPart.getContentType()).contains("text/plain");
            assertThat(textPart.getContent()).isEqualTo(request.getContentText());
        }
        if (request.getContentHtml() != null) {
            BodyPart htmlPart = alternative.getBodyPart(idx++);
            assertThat(htmlPart.getContentType()).contains("text/html");
            assertThat(htmlPart.getContent()).isEqualTo(request.getContentHtml());
        }
        if (expectHtmlAttachment) {
            BodyPart htmlAttachment = alternative.getBodyPart(idx++);
            assertThat(htmlAttachment.getFileName()).startsWith("INTTRA_BKG_");
            assertThat(htmlAttachment.getContentType()).contains("text/html");
        }
        if (expectOtherAttachment) {
            BodyPart otherAttachment = alternative.getBodyPart(idx++);
            assertThat(otherAttachment.getFileName()).isEqualTo("file.pdf");
            assertThat(otherAttachment.getContentType()).contains("application/pdf");
        }
        if (expectedPlaceholder != null) {
            BodyPart placeholder = alternative.getBodyPart(idx);
            assertThat(placeholder.getContentType()).contains("text/plain");
            assertThat(placeholder.getContent()).isEqualTo(expectedPlaceholder);
        }
    }
    
    static List<Object[]> mimeMessageEdgeCases() {
        // Helper for attachment bytes
        byte[] dummyPdf = new byte[] {1, 2, 3};
        
        return List.of(
            // 1. Both text and HTML, no attachments, no reply-to
            new Object[] {
                "Text and HTML, no attachments",
                buildRequest("from@example.com", "Test", "Plain", "<b>HTML</b>"),
                new HashMap<>(),
                1, 2, false, false, null, null
            },
            // 2. Only text, no HTML, no attachments
            new Object[] {
                "Only text",
                buildRequest("from@example.com", "Test", "Plain", null),
                new HashMap<>(),
                1, 1, false, false, null, null
            },
            // 3. Only HTML, no text, no attachments
            new Object[] {
                "Only HTML",
                buildRequest("from@example.com", "Test", null, "<b>HTML</b>"),
                new HashMap<>(),
                1, 1, false, false, null, null
            },
            // 4. Both text and HTML, HTML attachment requested, InttraReference present
            new Object[] {
                "HTML attachment present",
                buildRequest("from@example.com", "Test", "Plain", "<b>HTML</b>"),
                new HashMap<>(Map.of("IsIncludeHTMLAttachment", true, "InttraReference", "12345")),
                1, 3, true, false, null, null
            },
            // 5. HTML attachment requested, but InttraReference missing
            new Object[] {
                "HTML attachment, missing InttraReference",
                buildRequest("from@example.com", "Test", "Plain", "<b>HTML</b>"),
                new HashMap<>(Map.of("IsIncludeHTMLAttachment", true)),
                1, 3, true, false, null, null
            },
            // 6. HTML attachment requested, but HTML content is null
            new Object[] {
                "HTML attachment, but no HTML content",
                buildRequest("from@example.com", "Test", "Plain", null),
                new HashMap<>(Map.of("IsIncludeHTMLAttachment", true, "InttraReference", "12345")),
                1, 1, false, false, null, null
            },
            // 7. Other attachment present (PDF)
            new Object[] {
                "Other attachment (PDF)",
                buildRequest("from@example.com", "Test", "Plain", "<b>HTML</b>"),
                new HashMap<>(Map.of(
                    EmailContants.HAS_ATTACHMENT, true,
                    EmailContants.ATTACHMENT_TYPE, "pdf",
                    EmailContants.ATTACHMENT_STREAM, dummyPdf,
                    EmailContants.FILE_NAME, "file.pdf"
                )),
                1, 3, false, true, null, null
            },
            // 8. Both HTML and other attachment
            new Object[] {
                "HTML and other attachment",
                buildRequest("from@example.com", "Test", "Plain", "<b>HTML</b>"),
                new HashMap<>(Map.of(
                    "IsIncludeHTMLAttachment", true,
                    "InttraReference", "12345",
                    EmailContants.HAS_ATTACHMENT, true,
                    EmailContants.ATTACHMENT_TYPE, "pdf",
                    EmailContants.ATTACHMENT_STREAM, dummyPdf,
                    EmailContants.FILE_NAME, "file.pdf"
                )),
                1, 4, true, true, null, null
            },
            // 9. Reply-to address present
            new Object[] {
                "Reply-to present",
                buildRequest("from@example.com", "Test", "Plain", "<b>HTML</b>"),
                new HashMap<>(Map.of(EmailContants.REPLY_TO_ADDRESS, "reply@example.com")),
                1, 2, false, false, "reply@example.com", null
            },
            // 10. No content at all (should add placeholder)
            new Object[] {
                "No content, placeholder",
                buildRequest("from@example.com", "Test", null, null),
                new HashMap<>(),
                1, 1, false, false, null, "No content provided"
            }
        );
    }
    
    private static EmailRequest buildRequest(String from, String subject, String text, String html) {
        EmailRequest req = new EmailRequest();
        req.setSource(from);
        req.setSubject(subject);
        req.setContentText(text);
        req.setContentHtml(html);
        return req;
    }
}