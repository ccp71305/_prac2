package com.inttra.mercury.cloudsdk.email.impl;

import com.github.jknack.handlebars.Template;
import com.google.common.base.Strings;
import com.inttra.mercury.cloudsdk.email.api.EmailService;
import com.inttra.mercury.cloudsdk.email.api.MailContent;
import com.inttra.mercury.cloudsdk.email.api.TemplateService;
import com.inttra.mercury.cloudsdk.email.constants.EmailContants;
import com.inttra.mercury.cloudsdk.email.exception.SendEmailException;
import com.inttra.mercury.cloudsdk.email.legacy.api.EmailResultCollector;
import com.inttra.mercury.cloudsdk.email.legacy.api.EmailResultCollectorImpl;
import com.inttra.mercury.cloudsdk.email.legacy.api.EmailTemplatesLoader;
import com.inttra.mercury.cloudsdk.email.model.EmailRequest;
import com.inttra.mercury.cloudsdk.email.model.EmailSendResult;
import com.inttra.mercury.cloudsdk.email.model.HandlebarsEmailTemplate;
import com.inttra.mercury.cloudsdk.email.utils.EmailMimeUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.google.common.base.Strings;

import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.exception.SdkServiceException;
import software.amazon.awssdk.services.sesv2.SesV2Client;
import software.amazon.awssdk.services.sesv2.model.*;
import software.amazon.awssdk.core.SdkBytes;

import javax.inject.Inject;
import javax.inject.Singleton;
import javax.mail.internet.AddressException;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.UnsupportedEncodingException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Properties;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class EmailServiceImpl implements EmailService {
    private final SesV2Client sesClient;
    private final TemplateService templateService;
    private final EmailTemplatesLoader emailTemplatesLoader;
    private static final int MAX_RECIPIENTS_SIZE = 40;
    
    @Override
    public void sendEmail(String from, List<String> to, MailContent content) {
        validateEmailRequest(from, to, content);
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
        } catch (SdkClientException e) {
            log.error("AWS SDK error while sending email to {}: {}", String.join(", ", to), e.getMessage());
            throw new SendEmailException("AWS SDK error occurred", e);
        } catch (SdkServiceException e) {
            log.error("Service error while sending email to {}: {}", String.join(", ", to), e.getMessage());
            throw new SendEmailException("Service error occurred", e);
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
        } catch (SdkClientException e) {
            log.error("AWS SDK error while sending email to {}: {}", String.join(", ", to), e.getMessage());
            throw new SendEmailException("AWS SDK error occurred", e);
        } catch (SdkServiceException e) {
            log.error("Service error while sending email to {}: {}", String.join(", ", to), e.getMessage());
            throw new SendEmailException("Service error occurred", e);
        } catch (Exception e) {
            log.error("Failed to send templated email using template: {}", templateName, e);
            throw new SendEmailException("Failed to send templated email", e);
        }
    }
    
    private void validateEmailRequest(String from, List<String> to, MailContent content) {
        if (from == null || from.isBlank()) {
            throw new IllegalArgumentException("Sender email address cannot be null or blank");
        }
        if (to == null || to.isEmpty()) {
            throw new IllegalArgumentException("Recipient email list cannot be null or empty");
        }
        if (content == null || content.getSubject() == null || content.getSubject().isBlank()) {
            throw new IllegalArgumentException("Email content must have a valid subject");
        }
    }
    
    
    /**
     * Sends template-based emails to multiple recipients using AWS SES.
     * This method processes email templates, validates recipient addresses, and sends emails in batches.
     * It handles template rendering, MIME message creation, and raw email sending through AWS SES.
     *
     * @param templateName The name of the email template to use for the message content.
     * @param toEmails     A list of recipient email addresses. Addresses can be individual or comma-separated strings.
     * @param vars         A map of template variables to be substituted in the email template.
     *                     Common variables include:
     *                     <ul>
     *                       <li>{@code EmailContants.REPLY_TO_ADDRESS} - The reply-to email address.</li>
     *                       <li>{@code EmailContants.HAS_ATTACHMENT} - Boolean flag indicating if an attachment exists.</li>
     *                       <li>{@code REMOVE_NESTED_EMAIL_TAG} - Boolean flag for HTML structure formatting.</li>
     *                       <li>{@code IsIncludeHTMLAttachment} - Boolean flag for including HTML as attachment.</li>
     *                       <li>{@code InttraReference} - Reference number used for HTML attachment naming.</li>
     *                     </ul>
     * @return An {@link EmailResultCollector} object containing the results of all email send operations,
     *         including successful sends and failures. The collector provides methods to retrieve
     *         information about failed email addresses.
     *
     * @implNote This method requires the following imports to resolve compilation issues:
     *           <ul>
     *             <li>{@code java.io.ByteArrayOutputStream}</li>
     *             <li>{@code javax.mail.internet.MimeMessage}</li>
     *             <li>{@code java.nio.ByteBuffer}</li>
     *             <li>{@code software.amazon.awssdk.core.SdkBytes}</li>
     *             <li>{@code com.google.common.base.Strings}</li>
     *             <li>{@code com.inttra.mercury.cloudsdk.email.util.EmailMimeUtils}</li>
     *           </ul>
     */
    @Override
    public EmailResultCollector<EmailSendResult> sendTemplateEmail(String templateName, List<String> toEmails, Map<String, Object> vars) {
        
        EmailResultCollector<EmailSendResult> sendResults = new EmailResultCollectorImpl();
        
        try {
            // Input validation
            if (toEmails == null) {
                throw new IllegalArgumentException("Recipient email list cannot be null");
            }
            if (toEmails.isEmpty()) {
                throw new IllegalArgumentException("Recipient email list cannot be empty");
            }
            
            HandlebarsEmailTemplate handlebarsEmailTemplate = emailTemplatesLoader.getTemplate(templateName);
            
            // process emails
            if (!toEmails.isEmpty()) {
                Optional<String> commaSepEmails = toEmails.stream().filter(str -> str.contains(",")).findAny();
                if (commaSepEmails.isPresent()) {
                    toEmails = filterInvalidAddress(splitEmailsIfJoined(toEmails));
                } else {
                    toEmails = filterInvalidAddress(toEmails);
                }
            }
            
            // evaluate templates
            String source = evaluateTemplate(handlebarsEmailTemplate.getSource(), vars).orElse(null);
            String subject = evaluateTemplate(handlebarsEmailTemplate.getSubject(), vars).orElse(null);
            String contentHtml = evaluateTemplate(handlebarsEmailTemplate.getContentHtml(), vars).orElse(null);
            String contentText = evaluateTemplate(handlebarsEmailTemplate.getContentText(), vars).orElse(null);
            String replyToAddress = vars != null ? (String) vars.getOrDefault(EmailContants.REPLY_TO_ADDRESS, null) : null;
            
            // process batches of emails
            List<List<String>> partitionList = splitEmailEqually(toEmails);
            
            for (List<String> emails : partitionList) {
                try {
                    // Create email request
                    EmailRequest emailRequest = EmailRequest.builder()
                        .source(source)
                        .toEmail(emails)
                        .subject(subject)
                        .contentHtml(contentHtml)
                        .contentText(contentText)
                        .replyToAddress(replyToAddress)
                        .build();
                    
                    // Use direct SES client call
                    ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
                    
                    // Call EmailMimeUtils to create the MimeMessage based on the request and message configuration 
                    MimeMessage mimeMessage = EmailMimeUtils.createMimeMessage(emailRequest, vars);
                    mimeMessage.writeTo(outputStream);
                    
                    RawMessage rawMessage = RawMessage.builder()
                        .data(SdkBytes.fromByteBuffer(ByteBuffer.wrap(outputStream.toByteArray())))
                        .build();
                    
                    SendEmailRequest request = SendEmailRequest.builder()
                        .content(EmailContent.builder().raw(rawMessage).build())
                        .fromEmailAddress(emailRequest.getSource())
                        .destination(d -> d.toAddresses(emailRequest.getToEmail()))
                        .build();
                    
                    SendEmailResponse response = sesClient.sendEmail(request);
                    
                    sendResults.process(EmailSendResult.builder()
                        .messageId(response.messageId())
                        .emailAddress(Strings.nullToEmpty(String.join(",", emailRequest.getToEmail())))
                        .emailRequest(emailRequest)
                        .build());
                } catch (Exception e) {
                    SendEmailException wrappedException = new SendEmailException("Failed to send template email", e);
                    log.error("Failed to send template email to {}", String.join(", ", emails), e);
                    sendResults.process(EmailSendResult.builder()
                        .emailAddress(Strings.nullToEmpty(String.join(",", emails)))
                        .exception(wrappedException)
                        .build());
                }
            }
        } catch (Exception e) {
            SendEmailException wrappedException = new SendEmailException("Failed to send template email", e);
            log.error("Error occurred while processing template email: {}", templateName, e);
            sendResults.process(EmailSendResult.builder()
                .emailAddress("N/A")
                .exception(wrappedException)
                .build());
        }
        return sendResults;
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
    
    private Optional<String> evaluateTemplate(Template template, Map<String, Object> vars) {
        if (template == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(template.apply(vars));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
    
    private List<String> filterInvalidAddress(List<String> toEmails) {
        return toEmails.stream()
            .filter(e -> {
                try {
                    InternetAddress address = new InternetAddress(e, null);
                    address.validate();
                    return true;
                } catch (UnsupportedEncodingException | AddressException ex) {
                    log.error("Filter invalid email address: {}, reason: {}", e, ex.getMessage());
                }
                return false;
            })
            .collect(Collectors.toList());
    }
    
    private List<List<String>> splitEmailEqually(List<String> toEmails) {
        List<List<String>> partitions = new ArrayList<>();
        for (int i = 0; i < toEmails.size(); i += MAX_RECIPIENTS_SIZE) {
            partitions.add(toEmails.subList(i, Math.min(i + MAX_RECIPIENTS_SIZE, toEmails.size())));
        }
        return partitions;
    }
    
    private List<String> splitEmailsIfJoined(List<String> toEmails) {
        return Stream.of(toEmails)
            .flatMap(Collection::stream)
            .flatMap(str -> Arrays.stream(str.split(",")))
            .map(String::trim)
            .collect(Collectors.toList());
    }
}
