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
import java.nio.ByteBuffer;
import java.util.Map;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
/**
 * Implementation of the {@link EmailService} interface using AWS SES.
 *
 * <p>This class provides methods for sending emails and templated emails using Amazon Simple Email Service (SES).
 * It includes functionality for validating email requests, processing templates, and handling exceptions during
 * email sending operations.</p>
 *
 * <p>Key features:</p>
 * <ul>
 *   <li>Supports sending plain emails and emails with templates.</li>
 *   <li>Validates email addresses and content before sending.</li>
 *   <li>Handles batching of recipients to comply with SES limits.</li>
 *   <li>Logs detailed information about email sending operations and errors.</li>
 * </ul>
 *
 * <p>Usage:</p>
 * <pre>
 * EmailService emailService = EmailClientFactory.createDefaultSesClient();
 * emailService.sendEmail("sender@example.com", List.of("recipient@example.com"), mailContent);
 * </pre>
 *
 * <p>Note: This class is annotated with {@link Singleton} to ensure a single instance is used throughout the application.</p>
 */
public class SesEmailServiceImpl implements EmailService {
    private final SesV2Client sesClient;
    private final TemplateService templateService;
    private final EmailTemplatesLoader emailTemplatesLoader;
    private static final int MAX_RECIPIENTS_SIZE = 40;
    
    /**
     * Sends a basic email to a specified list of recipients.
     *
     * This method validates the email request and delegates the 
     * actual email sending to a more comprehensive email sending 
     * method, without including CC or BCC recipients.
     *
     * @param from The sender's email address. Cannot be null or blank.
     * @param to A list of recipient email addresses. Cannot be null or empty.
     * @param content The content of the email, including subject, body, 
     *                and optional attachments. Cannot be null or have 
     *                a blank subject.
     */
    @Override
    public void sendEmail(String from, List<String> to, MailContent content) {
        validateEmailRequest(from, to, content);
        sendEmail(from, to, null, null, content);
    }
    
    /**
     * Sends an email using the AWS Simple Email Service (SES) client. 
     *
     * This method supports sending emails with multiple recipients, 
     * optional CC and BCC addresses, and custom email content including 
     * subject, body, and attachments.
     *
     * @param from The sender's email address. Must not be null or blank.
     * @param to A list of recipient email addresses. Must not be null or empty.
     * @param cc A list of CC recipient email addresses. Can be null or empty.
     * @param bcc A list of BCC recipient email addresses. Can be null or empty.
     * @param content The content of the email, including subject, body, and optional attachments. Must not be null or have a blank subject.
     * @throws IllegalArgumentException if the sender's email address, recipient list, or email content is invalid.
     * @throws SendEmailException if an error occurs while sending the email or processing the request, including service or SDK errors.
     */
    @Override
    public void sendEmail(String from, List<String> to, List<String> cc, List<String> bcc, MailContent content) {
        validateEmailRequest(from, to, content);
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
    
    /**
     * Sends a templated email to a specified list of recipients.
     *
     * This method processes an email template using the provided template name and data,
     * constructs the email content, and sends it to the specified recipients. It handles
     * exceptions related to AWS SDK and service issues during the email sending process.
     *
     * @param from The sender's email address. Must not be null or blank.
     * @param to A list of recipient email addresses. Must not be null or empty.
     * @param templateName The name of the email template to use for generating the message content.
     *                     Must not be null or empty.
     * @param templateData A map containing template placeholders and their corresponding values.
     *                     Used for substituting data into the template. Can be null or empty.
     * @throws IllegalArgumentException if the provided sender address, recipient addresses, or template information is invalid.
     * @throws SendEmailException if any error occurs during email sending or template processing.
     */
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
    
    /**
     * Validates the input parameters for an email request.
     *
     * Checks if the sender's email address, recipient list, and email content are valid.
     * Throws {@link IllegalArgumentException} if any validation fails.
     *
     * @param from The sender's email address. Cannot be null or blank.
     * @param to A list of recipient email addresses. Cannot be null or empty.
     * @param content The content of the email, including subject, body, and optional attachments. 
     *                Must not be null or have a blank subject.
     * @throws IllegalArgumentException if any of the input parameters are invalid.
     */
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
     * Existing Inttra application clients uses this method to send template emails.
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
            
            // existing implementation uses EmailTemplatesLocader to load templates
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
    
    
    /**
     * Builds and returns a {@link Destination} object containing the specified 
     * "to", "cc", and "bcc" email address lists. If any of the input lists 
     * are null, they will be replaced with empty lists.
     *
     * @param to a list of recipient email addresses for the "to" field. Can be null or empty.
     * @param cc a list of recipient email addresses for the "cc" field. Can be null or empty.
     * @param bcc a list of recipient email addresses for the "bcc" field. Can be null or empty.
     * @return a {@link Destination} object populated with the provided addresses, defaulting to
     *         empty lists for any null inputs.
     */
    private Destination buildDestination(List<String> to, List<String> cc, List<String> bcc) {
        return Destination.builder()
            .toAddresses(Optional.ofNullable(to).orElse(List.of()))
            .ccAddresses(Optional.ofNullable(cc).orElse(List.of()))
            .bccAddresses(Optional.ofNullable(bcc).orElse(List.of()))
            .build();
    }
    
    /**
     * Constructs an {@link EmailContent} object based on the provided {@link MailContent}.
     *
     * This method builds the email message's subject, HTML body, and plain text body using the data 
     * provided in the {@link MailContent}. The constructed {@link EmailContent} is then returned, 
     * encapsulating the message configuration for further processing or sending.
     *
     * @param content A {@link MailContent} instance containing the email's subject, HTML body, 
     *                and plain text body. Must not be null.
     * @return An {@link EmailContent} object that encapsulates the email message's subject, body, 
     *         and other configuration based on the provided {@link MailContent}.
     */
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
    
    /**
     * Evaluates an email template with the provided variables and returns the rendered result.
     *
     * This method substitutes the variables in the template and generates the output as a string.
     * If the template is null, it returns an empty {@link Optional}.
     * If an {@link IOException} occurs during the template rendering, it wraps and rethrows it as an {@link UncheckedIOException}.
     *
     * @param template The {@link Template} to be evaluated. Can be null, in which case an empty {@link Optional} is returned.
     * @param vars A map of variables to be substituted into the template. Can be empty or null.
     * @return An {@link Optional} containing the rendered template as a string, or empty if the {@code template} is null.
     * @throws UncheckedIOException if an error occurs during the template evaluation process.
     */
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
    
    /**
     * Filters out invalid email addresses from the provided list.
     *
     * @param toEmails the list of email addresses to be validated and filtered
     * @return a list of valid email addresses
     */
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
    
    /**
     * Splits a list of email addresses into smaller sub-lists, each containing a maximum
     * number of elements defined by MAX_RECIPIENTS_SIZE.
     *
     * @param toEmails the list of email addresses to be split
     * @return a list of sub-lists, where each sub-list contains at most MAX_RECIPIENTS_SIZE email addresses
     */
    private List<List<String>> splitEmailEqually(List<String> toEmails) {
        List<List<String>> partitions = new ArrayList<>();
        for (int i = 0; i < toEmails.size(); i += MAX_RECIPIENTS_SIZE) {
            partitions.add(toEmails.subList(i, Math.min(i + MAX_RECIPIENTS_SIZE, toEmails.size())));
        }
        return partitions;
    }
    
    /**
     * Splits joined email addresses into a list of individual email strings.
     * This method processes a list of strings, where each string may contain 
     * comma-separated email addresses, and returns a list of emails as individual entries.
     *
     * @param toEmails a list of strings, where each string may have one or more comma-separated email addresses
     * @return a list of individual email addresses obtained by splitting and trimming the input strings
     */
    private List<String> splitEmailsIfJoined(List<String> toEmails) {
        return Stream.of(toEmails)
            .flatMap(Collection::stream)
            .flatMap(str -> Arrays.stream(str.split(",")))
            .map(String::trim)
            .collect(Collectors.toList());
    }
}
