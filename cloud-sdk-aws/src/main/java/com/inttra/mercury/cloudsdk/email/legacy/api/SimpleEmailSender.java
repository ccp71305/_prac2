package com.inttra.mercury.cloudsdk.email.legacy.api;

import software.amazon.awssdk.services.sesv2.SesV2Client;
import software.amazon.awssdk.services.sesv2.model.Content;
import software.amazon.awssdk.services.sesv2.model.Destination;
import software.amazon.awssdk.services.sesv2.model.EmailContent;
import software.amazon.awssdk.services.sesv2.model.SendEmailRequest;
import software.amazon.awssdk.services.sesv2.model.SendEmailResponse;

import com.google.common.base.Strings;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.inttra.mercury.cloudsdk.email.legacy.model.EmailMessage;
import com.inttra.mercury.cloudsdk.email.model.EmailSendResult;
import lombok.extern.slf4j.Slf4j;


import javax.mail.internet.InternetAddress;
import java.io.UncheckedIOException;
import java.io.UnsupportedEncodingException;
import java.util.Collections;

@Slf4j
@Singleton
@Deprecated(since = "2.0.0", forRemoval = true)
public class SimpleEmailSender {

    private final SesV2Client sesV2Client;

    @Inject
    public SimpleEmailSender(SesV2Client sesV2Client) {
        this.sesV2Client = sesV2Client;
    }

    public EmailSendResult sendEmail(EmailMessage content) {
        log.info("Subject Line: {}", content.getSubject());
        if (content.getToEmail() == null || content.getToEmail().length == 0) {
            log.error("No email recipient is set");
            return null;
        }

        String toEmail = content.getToEmail()[0];
        
        // Create the email content parts
        Content subject = Content.builder()
            .data(replaceLinebreak(content.getSubject()))
            .build();
        
        // Build the email content
        EmailContent.Builder emailContentBuilder = EmailContent.builder();
        
        // In SES V2 API, the "simple" email content uses separate content objects
        software.amazon.awssdk.services.sesv2.model.Message.Builder messageBuilder =
            software.amazon.awssdk.services.sesv2.model.Message.builder()
                .subject(subject);
        
        // Add HTML body if exists
        if (content.getContentHtml() != null) {
            messageBuilder.body(b -> b.html(c -> c.data(content.getContentHtml())));
        }
        
        // Add text body if exists
        if (content.getContentText() != null) {
            messageBuilder.body(b -> b.text(c -> c.data(content.getContentText())));
        }
        
        // Build the message with the content
        software.amazon.awssdk.services.sesv2.model.Message message = messageBuilder.build();

        // Create the email sending request
        SendEmailRequest request = SendEmailRequest.builder()
            .fromEmailAddress(content.getSource())
            .destination(Destination.builder()
                .toAddresses(Collections.singletonList(toAddress(toEmail, null)))
                .build())
            .content(EmailContent.builder()
                .simple(software.amazon.awssdk.services.sesv2.model.Message.builder()
                    .subject(subject)
                    .body(b -> {
                        if (content.getContentHtml() != null) {
                            b.html(c -> c.data(content.getContentHtml()));
                        }
                        if (content.getContentText() != null) {
                            b.text(c -> c.data(content.getContentText()));
                        }
                    })
                    .build())
                .build())
            .build();
        
        try {
            SendEmailResponse response = sesV2Client.sendEmail(request);
            String messageId = response.messageId();
            log.info("Sent email to {} from {} with id {}", content.getToEmail(), content.getSource(), messageId);
            return EmailSendResult.builder().messageId(messageId).emailAddress(toEmail).build();
        } catch (RuntimeException e) {
            log.error("Unable to send email: ", e);
            return EmailSendResult.builder().emailAddress(Strings.nullToEmpty(toEmail))
                .exception(e).build();
        }
    }

    /**
     * In case email subject generated contains line break which block email to be sent out
     */
    private String replaceLinebreak(String input) {
        if (input != null) {
            return input.replaceAll("[\\t\\n\\r]+"," ");
        }
        return input;
    }

    private String toAddress(String toEmail, String toName) {
        if (toName == null) {
            return toEmail;
        } else {
            try {
                return new InternetAddress(toEmail, toName).toString();
            } catch (UnsupportedEncodingException e) {
                throw new UncheckedIOException(e);
            }
        }
    }
}
