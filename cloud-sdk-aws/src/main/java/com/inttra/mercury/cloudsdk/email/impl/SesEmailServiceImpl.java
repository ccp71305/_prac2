package com.inttra.mercury.cloudsdk.email.impl;

import com.github.jknack.handlebars.Template;
import com.google.common.base.Strings;
import com.google.inject.Inject;
import com.google.inject.Singleton;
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
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.exception.SdkServiceException;
import software.amazon.awssdk.services.sesv2.SesV2Client;
import software.amazon.awssdk.services.sesv2.model.Body;
import software.amazon.awssdk.services.sesv2.model.Destination;
import software.amazon.awssdk.services.sesv2.model.EmailContent;
import software.amazon.awssdk.services.sesv2.model.Message;
import software.amazon.awssdk.services.sesv2.model.RawMessage;
import software.amazon.awssdk.services.sesv2.model.SendEmailRequest;
import software.amazon.awssdk.services.sesv2.model.SendEmailResponse;

import javax.mail.internet.AddressException;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.UnsupportedEncodingException;
import java.nio.ByteBuffer;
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
            logDebugMessage(to, response);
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
     * NB: For context: Existing Inttra application clients will use this method to send template emails.
     * This method is refactored from 'HandlebarsTempleateEmailSender', and the latter will be deprecated and 
     * removed once all Inttra applications migrate to AWS SDK 2.x and use the new SES library. 
     * <p> 
     *     
     * Sends template-based emails to multiple recipients using AWS SES.
     * The method processes the template with the provided variables, validates the input email addresses,
     * MIME message creation, and sends the template email in batches. 
     * It collects the results of the send operation in a collector.
     *
     * @param templateName The name of the email template to be used for the email content.
     * @param toEmails A list of recipient email addresses.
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
     *         including successful sending and failures. The collector provides methods to retrieve
     *         information about failed email addresses.
     */
    @Override
    public EmailResultCollector<EmailSendResult> sendTemplateEmail(String templateName, List<String> toEmails, Map<String, Object> vars) {
        
        EmailResultCollector<EmailSendResult> sendResults = new EmailResultCollectorImpl();
        
        try {
            validateInputs(toEmails);
            List<String> processedEmails = processEmailAddresses(toEmails);
            TemplateContent templateContent = processTemplate(templateName, vars);
            sendEmailBatches(processedEmails, templateContent, vars, sendResults);
            
        } catch (Exception e) {
            handleGlobalError(templateName, sendResults, e);
        }
        return sendResults;
    }
    
    /**
     * Validates the provided list of recipient email addresses.
     * Checks if the list is null or empty and throws an exception if invalid.
     *
     * @param toEmails the list of recipient email addresses to validate
     * @throws IllegalArgumentException if the provided list is null or empty
     */
    private void validateInputs(List<String> toEmails) {
        if (toEmails == null || toEmails.isEmpty()) {
            throw new IllegalArgumentException("Recipient email list cannot be null or empty");
        }
    }
    
    /**
     * Processes a list of email addresses by splitting any joined addresses, filtering out invalid ones.
     *
     * @param toEmails the list of email addresses to process. May contain joined addresses separated by commas.
     * @return a list of valid email addresses after processing. Returns an empty list if no valid addresses are found.
     */
    private List<String> processEmailAddresses(List<String> toEmails) {
        if (toEmails.stream().anyMatch(str -> str.contains(","))) {
            return filterInvalidAddress(splitEmailsIfJoined(toEmails));
        }
        return filterInvalidAddress(toEmails);
    }
    
    @lombok.Getter
    @lombok.Builder
    private static class TemplateContent {
        private final String source;
        private final String subject;
        private final String contentHtml;
        private final String contentText;
        private final String replyToAddress;
    }
    
    /**
     * Processes a given email template using the specified template name and variables  
     * and returns the rendered template content.
     *
     * @param templateName the name of the template to be processed
     * @param vars a map containing variables to populate the template
     * @return a {@code TemplateContent} object containing the rendered template's components,
     *         such as source, subject, content in HTML and text format, and the reply-to address.
     */
    private TemplateContent processTemplate(String templateName, Map<String, Object> vars) {
        
        HandlebarsEmailTemplate template = emailTemplatesLoader.getTemplate(templateName);
        
        return TemplateContent.builder()
            .source(evaluateTemplate(template.getSource(), vars).orElse(null))
            .subject(evaluateTemplate(template.getSubject(), vars).orElse(null))
            .contentHtml(evaluateTemplate(template.getContentHtml(), vars).orElse(null))
            .contentText(evaluateTemplate(template.getContentText(), vars).orElse(null))
            .replyToAddress(extractReplyToAddress(vars))
            .build();
    }
    
    /**
     * Extracts the reply-to email address from the given variables map.
     *
     * @param vars a map containing variables where the reply-to address might be stored
     * @return the reply-to email address if present in the map, or null if not found or if the map is null
     */
    private String extractReplyToAddress(Map<String, Object> vars) {
        return vars != null ? (String) vars.getOrDefault(EmailContants.REPLY_TO_ADDRESS, null) : null;
    }
    
    /**
     * Sends emails in batches to ensure better handling and processing. Each batch is sent
     * individually, and any errors or successes are collected and processed.
     *
     * @param emails           the list of email addresses to which the emails are to be sent
     * @param templateContent  the content of the email template to be used for sending emails
     * @param vars             the variables to be passed and substituted within the email template
     * @param sendResults      the collector to track the results of the email send operations
     */
    private void sendEmailBatches(List<String> emails, TemplateContent templateContent,
                                  Map<String, Object> vars, EmailResultCollector<EmailSendResult> sendResults) {
        
        List<List<String>> batches = splitEmailEqually(emails);
        
        for (List<String> batch : batches) {
            try {
                SendEmailResponse response = sendSingleBatch(batch, templateContent, vars);
                processSuccessResult(batch, response, templateContent, sendResults);
                logDebugMessage(batch, response);
                
            } catch (Exception e) {
                processErrorResult(batch, e, sendResults);
            }
        }
    }
    
    private SendEmailResponse sendSingleBatch(List<String> emails, TemplateContent templateContent,
                                              Map<String, Object> vars) throws Exception {
        EmailRequest emailRequest = createEmailRequest(emails, templateContent);
        RawMessage rawMessage = createRawMessage(emailRequest, vars);
        SendEmailRequest request = createSendEmailRequest(emailRequest, rawMessage);
        return sesClient.sendEmail(request);
    }
    
    private EmailRequest createEmailRequest(List<String> emails, TemplateContent templateContent) {
        return EmailRequest.builder()
            .source(templateContent.getSource())
            .toEmail(emails)
            .subject(templateContent.getSubject())
            .contentHtml(templateContent.getContentHtml())
            .contentText(templateContent.getContentText())
            .replyToAddress(templateContent.getReplyToAddress())
            .build();
    }
    
    private RawMessage createRawMessage(EmailRequest emailRequest, Map<String, Object> vars) throws Exception {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        MimeMessage mimeMessage = EmailMimeUtils.createMimeMessage(emailRequest, vars);
        mimeMessage.writeTo(outputStream);
        
        return RawMessage.builder()
            .data(SdkBytes.fromByteBuffer(ByteBuffer.wrap(outputStream.toByteArray())))
            .build();
    }
    
    private SendEmailRequest createSendEmailRequest(EmailRequest emailRequest, RawMessage rawMessage) {
        return SendEmailRequest.builder()
            .content(EmailContent.builder().raw(rawMessage).build())
            .fromEmailAddress(emailRequest.getSource())
            .destination(d -> d.toAddresses(emailRequest.getToEmail()))
            .build();
    }
    
    private void processSuccessResult(List<String> emails, SendEmailResponse response,
                                      TemplateContent templateContent, EmailResultCollector<EmailSendResult> sendResults) {
        EmailRequest emailRequest = createEmailRequest(emails, templateContent);
        sendResults.process(EmailSendResult.builder()
            .messageId(response.messageId())
            .emailAddress(Strings.nullToEmpty(String.join(",", emails)))
            .emailRequest(emailRequest)
            .build());
    }
    
    private static void logDebugMessage(List<String> batch, SendEmailResponse response) {
        
        log.debug("Email sent successfully to {} with messageId: {}", String.join(", ", batch), 
            response.messageId());
    }
    
    private void processErrorResult(List<String> emails, Exception e,
                                    EmailResultCollector<EmailSendResult> sendResults) {
        SendEmailException wrappedException = new SendEmailException("Failed to send template email", e);
        log.error("Failed to send template email to {}", String.join(", ", emails), e);
        sendResults.process(EmailSendResult.builder()
            .emailAddress(Strings.nullToEmpty(String.join(",", emails)))
            .exception(wrappedException)
            .build());
    }
    
    private void handleGlobalError(String templateName, EmailResultCollector<EmailSendResult> sendResults,
                                   Exception e) {
        SendEmailException wrappedException = new SendEmailException("Failed to send template email", e);
        log.error("Error occurred while processing template email: {}", templateName, e);
        sendResults.process(EmailSendResult.builder()
            .emailAddress("N/A")
            .exception(wrappedException)
            .build());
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
        final String htmlBody = content.getHtmlBody();
        final String textBody = content.getTextBody();
        
        Body.Builder bodyBuilder = Body.builder();
        if (!Strings.isNullOrEmpty(htmlBody)) {
            bodyBuilder.html(h -> h.data(htmlBody));
        }
        if (!Strings.isNullOrEmpty(textBody)) {
            bodyBuilder.text(t -> t.data(textBody));
        }
        
        Message message = Message.builder()
            .subject(s -> s.data(content.getSubject()))
            .body(bodyBuilder.build())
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
