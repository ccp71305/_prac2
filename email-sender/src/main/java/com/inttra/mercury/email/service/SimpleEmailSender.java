package com.inttra.mercury.email.service;

import com.amazonaws.services.simpleemail.AmazonSimpleEmailService;
import com.amazonaws.services.simpleemail.model.Body;
import com.amazonaws.services.simpleemail.model.Content;
import com.amazonaws.services.simpleemail.model.Destination;
import com.amazonaws.services.simpleemail.model.Message;
import com.amazonaws.services.simpleemail.model.SendEmailRequest;
import com.google.common.base.Strings;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.inttra.mercury.email.model.EmailContent;
import com.inttra.mercury.email.model.EmailSendResult;
import lombok.extern.slf4j.Slf4j;

import javax.mail.internet.InternetAddress;
import java.io.UncheckedIOException;
import java.io.UnsupportedEncodingException;

@Slf4j
@Singleton
@Deprecated
public class SimpleEmailSender {

    private final AmazonSimpleEmailService amazonSimpleEmailService;

    @Inject
    public SimpleEmailSender(AmazonSimpleEmailService amazonSimpleEmailService) {
        this.amazonSimpleEmailService = amazonSimpleEmailService;
    }

    public EmailSendResult sendEmail(EmailContent content) {
        log.info("Subject Line: {}", content.getSubject());
        if (content.getToEmail() == null || content.getToEmail().length == 0) {
            log.error("No email recipient is set");
            return null;
        }

        String toEmail = content.getToEmail()[0];
        Body body = new Body();
        if (content.getContentHtml() != null) {
            body.withHtml(new Content().withData(content.getContentHtml()));
        }
        if (content.getContentText() != null) {
            body.withText(new Content().withData(content.getContentText()));
        }
        SendEmailRequest request = new SendEmailRequest()
            .withSource(content.getSource())
            .withDestination(new Destination()
                .withToAddresses(new String[]{toAddress(toEmail, null)}))
            .withMessage(new Message()
                .withSubject(new Content().withData(replaceLinebreak(content.getSubject())))
                .withBody(body));

        try {
            String messageId = amazonSimpleEmailService.sendEmail(request).getMessageId();
            log.info("Sent email to {} from {} with id {}", content.getToEmail(), content.getSource(), messageId);
            return EmailSendResult.builder().messageId(messageId).emailAddress(toEmail).emailContent(content).build();
        } catch (RuntimeException e) {
            log.error("Unable to send email: ", e);
            return EmailSendResult.builder().emailAddress(Strings.nullToEmpty(toEmail))
                .emailContent(content)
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
