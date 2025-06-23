package com.inttra.mercury.cloudsdk.email.legacy.api;

import com.github.jknack.handlebars.Template;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.inttra.mercury.cloudsdk.email.constants.EmailContants;
import com.inttra.mercury.cloudsdk.email.legacy.model.EmailMessage;
import com.inttra.mercury.cloudsdk.email.model.EmailRequest;
import com.inttra.mercury.cloudsdk.email.model.EmailSendResult;
import com.inttra.mercury.cloudsdk.email.model.HandlebarsEmailTemplate;
import lombok.extern.slf4j.Slf4j;

import javax.mail.internet.AddressException;
import javax.mail.internet.InternetAddress;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.UnsupportedEncodingException;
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
@Deprecated(since = "2.0.0", forRemoval = true)

public class HandlebarsTemplateEmailSender implements TemplateEmailSender {
    
    /** deprecated
     * this is existing implementation used in Inttra applications from email-sender library.
     * During AWS SDK upgrade, applications will be updated to use the new SesEmailServiceImpl 
     * This class will be removed once all applications are upgraded to AWS SDK 2.x and the new 
     * SES Email library 
     */
    private SimpleEmailSender simpleEmailSender;
    private RawEmailSender rawEmailSender;
    private EmailTemplatesLoader emailTemplatesLoader;
    private static final int MAX_RECIPIENTS_SIZE = 40;

    @Inject
    public HandlebarsTemplateEmailSender(SimpleEmailSender simpleEmailSender,
                                         RawEmailSender rawEmailSender,
                                         EmailTemplatesLoader emailTemplatesLoader) {
        this.simpleEmailSender = simpleEmailSender;
        this.rawEmailSender = rawEmailSender;
        this.emailTemplatesLoader = emailTemplatesLoader;
    }

    @Override
    public EmailSendResult sendTemplateEmail(String templateName,
                                             String toEmail,
                                             String toName,
                                             Map<String, Object> vars) {

        return simpleEmailSender.sendEmail(generateEmail(templateName, toEmail, toName, vars));
    }
    
    protected EmailMessage generateEmail(String templateName,
                                         String toEmail,
                                         String toName,
                                         Map<String, Object> vars) {

    	HandlebarsEmailTemplate handlebarsEmailTemplate = emailTemplatesLoader.getTemplate(templateName);
    	
    	return new EmailMessage(
                new String[]{toEmail},
                evaluateTemplate(handlebarsEmailTemplate.getSource(), vars).orElse(null),
                evaluateTemplate(handlebarsEmailTemplate.getSubject(), vars).orElse(null),
                evaluateTemplate(handlebarsEmailTemplate.getContentHtml(), vars).orElse(null),
                evaluateTemplate(handlebarsEmailTemplate.getContentText(), vars).orElse(null)
            );
    	
    }

    @Override
    public EmailResultCollector<EmailSendResult> sendTemplateEmail(String templateName,
                                                                   List<String> toEmails,
                                                                   Map<String, Object> vars) {
        HandlebarsEmailTemplate handlebarsEmailTemplate = emailTemplatesLoader.getTemplate(templateName);
        if(!toEmails.isEmpty()){
            Optional<String> commaSepEmails = toEmails.stream().filter(str -> str.contains(",")).findAny();
            if(commaSepEmails.isPresent()) {
                toEmails = filterInvalidAddress(splitEmailsIfJoined(toEmails));
            }else{
                toEmails = filterInvalidAddress(toEmails);
            }
        }
        String source = evaluateTemplate(handlebarsEmailTemplate.getSource(), vars).orElse(null);
        String subject = evaluateTemplate(handlebarsEmailTemplate.getSubject(), vars).orElse(null);
        String contentHtml = evaluateTemplate(handlebarsEmailTemplate.getContentHtml(), vars).orElse(null);
        String contentText = evaluateTemplate(handlebarsEmailTemplate.getContentText(), vars).orElse(null);
        String replyToAddress = vars != null ? (String)vars.getOrDefault(EmailContants.REPLY_TO_ADDRESS,null) : null;
        
        EmailResultCollector<EmailSendResult> sendResults = new EmailResultCollectorImpl();

        // AWS SES Email recipients list size is up to maximum 50
        List<List<String>> partitionList = splitEmailEqually(toEmails);
        partitionList.forEach(p -> {
                EmailMessage content = new EmailMessage(p.toArray(new String[p.size()]),
                                                        source, subject, contentHtml, contentText, replyToAddress);
            
            EmailRequest emailRequest = EmailRequest.builder()
                .source(content.getSource())
                .toEmail(Arrays.asList(content.getToEmail()))
                .subject(content.getSubject())
                .contentHtml(content.getContentHtml())
                .contentText(content.getContentText())
                .replyToAddress(content.getReplyToAddress())
                .build();
            
            sendResults.process(rawEmailSender.sendEmail(emailRequest, vars));
            });
        return sendResults;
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

    public List<String> filterInvalidAddress(List<String> toEmails) {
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
    
    // Splits a comma separated list of emails to a list of individual emails 
    private List<String> splitEmailsIfJoined(List<String> toEmails){        
        return Stream.of(toEmails)// Stream of List<String>
            .flatMap(Collection::stream) // Stream of String
            .flatMap(str -> Arrays.stream(str.split(","))) 
            .map(String::trim) // trim any leading/trailing white spaces
            .collect(Collectors.toList());
    }
}
