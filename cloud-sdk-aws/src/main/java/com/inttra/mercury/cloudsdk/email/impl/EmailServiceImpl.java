package com.inttra.mercury.cloudsdk.email.impl;

import com.inttra.mercury.cloudsdk.email.api.EmailService;
import com.inttra.mercury.cloudsdk.email.api.MailContent;
import com.inttra.mercury.cloudsdk.email.api.TemplateService;
import com.inttra.mercury.cloudsdk.email.exception.SendEmailException;
import com.inttra.mercury.cloudsdk.email.legacy.api.RawEmailSender;
import com.inttra.mercury.cloudsdk.email.model.EmailRequest;
import com.inttra.mercury.cloudsdk.email.model.EmailSendResult;
import com.inttra.mercury.cloudsdk.email.model.RawEmailContent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.sesv2.SesV2Client;
import software.amazon.awssdk.services.sesv2.model.*;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class EmailServiceImpl implements EmailService {
    private final SesV2Client sesClient;
    private final RawEmailSender rawEmailSender;
    private final TemplateService templateService;
    
    @Override
    public void sendEmail(String from, List<String> to, MailContent content) {
        sendEmail(from, to, null, null, content);
    }
    
    @Override
    public void sendEmail(String from, List<String> to, List<String> cc, List<String> bcc, MailContent content) {
        try {
            SendEmailRequest request = SendEmailRequest.builder()
                .fromEmailAddress(from)
                .destination(buildDestination(to, cc, bcc))
                .content(buildEmailContent(content))
                .build();
            
            SendEmailResponse response = sesClient.sendEmail(request);
            log.debug("Email sent successfully to {} with messageId: {}",
                String.join(", ", to), response.messageId());
        } catch (Exception e) {
            log.error("Failed to send email to {}", String.join(", ", to), e);
            throw new SendEmailException("Failed to send email", e);
        }
    }
    
    @Override
    public void sendTemplatedEmail(String from, List<String> to, String templateName, Map<String, String> templateData) {
        try {
            String processedHtml = templateService.processTemplate(templateName, templateData);
            MailContent content = MailContentImpl.builder()
                .subject(templateData.getOrDefault("subject", ""))
                .htmlBody(processedHtml)
                .textBody(templateData.getOrDefault("textBody", ""))
                .build();
            
            sendEmail(from, to, content);
        } catch (Exception e) {
            log.error("Failed to send templated email using template: {}", templateName, e);
            throw new SendEmailException("Failed to send templated email", e);
        }
    }
    
    @Override
    public void sendRawEmail(String from, List<String> to, RawEmailContent rawContent) {
        EmailRequest emailRequest = EmailRequest.builder()
            .source(from)
            .toEmail(to)
            .subject(rawContent.getSubject())
            .contentText(rawContent.getTextContent())
            .contentHtml(rawContent.getHtmlContent())
            .build();
        
        EmailSendResult result = rawEmailSender.sendEmail(emailRequest, Map.of());
        if (result.getException() != null) {
            throw new SendEmailException("Failed to send raw email", result.getException());
        }
    }
    
    private Destination buildDestination(List<String> to, List<String> cc, List<String> bcc) {
        return Destination.builder()
            .toAddresses(Optional.ofNullable(to).orElse(List.of()))
            .ccAddresses(Optional.ofNullable(cc).orElse(List.of()))
            .bccAddresses(Optional.ofNullable(bcc).orElse(List.of()))
            .build();
    }
    
    private EmailContent buildEmailContent(MailContent content) {
        Message message = Message.builder()
            .subject(b -> b.data(content.getSubject()))
            .body(b -> b
                .html(h -> h.data(content.getHtmlBody()))
                .text(t -> t.data(content.getTextBody())))
            .build();
        
        return EmailContent.builder()
            .simple(message)
            .build();
    }
}
