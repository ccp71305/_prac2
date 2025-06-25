package com.inttra.mercury.cloudsdk.email.legacy.api;

import com.inttra.mercury.cloudsdk.email.impl.SesEmailServiceImpl;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.sesv2.SesV2Client;
import software.amazon.awssdk.services.sesv2.model.SendEmailRequest;
import software.amazon.awssdk.services.sesv2.model.SendEmailResponse;
import software.amazon.awssdk.services.sesv2.model.RawMessage;

import com.google.common.base.Strings;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.inttra.mercury.cloudsdk.email.constants.EmailContants;
import com.inttra.mercury.cloudsdk.email.model.EmailRequest;
import com.inttra.mercury.cloudsdk.email.model.EmailSendResult;
import com.inttra.mercury.cloudsdk.email.model.EmailAttachmentType;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import javax.activation.DataHandler;
import javax.activation.DataSource;
import javax.mail.BodyPart;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;
import javax.mail.util.ByteArrayDataSource;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Properties;

@Slf4j
@Singleton
@Deprecated(since = "2.0.0", forRemoval = true)
public class RawEmailSender {
    
    /**
     * @deprecated This class is deprecated and will be removed in a future release.
     * Use {@link SesEmailServiceImpl} directly instead, which now handles all email
     * sending operations directly with AWS SES.
     * ALso the nested email business logic have been extracted to EmailMimeUtils
     */

    public static String REMOVE_NESTED_EMAIL_TAG = "removeNestedEmailTag";
    private final SesV2Client sesV2Client;

    @Inject
    public RawEmailSender(SesV2Client sesV2Client) {
        this.sesV2Client = sesV2Client;
    }

    public EmailSendResult sendEmail(EmailRequest content) {
        return sendEmail(content, null);
    }

    public EmailSendResult sendEmail(EmailRequest content, Map<String,Object> vars) {
        try {
            // Create the raw email request
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            MimeMessage message = createRawEmailRequest(content, vars);
            message.writeTo(outputStream);
            
            // Build the raw message
            RawMessage rawMessage = RawMessage.builder()
                .data(SdkBytes.fromByteBuffer(ByteBuffer.wrap(outputStream.toByteArray())))
                .build();
            
            // Build email content
            software.amazon.awssdk.services.sesv2.model.EmailContent emailContent =
                software.amazon.awssdk.services.sesv2.model.EmailContent.builder()
                    .raw(rawMessage)
                    .build();
            
            // Build the send email request
            SendEmailRequest request = SendEmailRequest.builder()
                .content(emailContent)
                .fromEmailAddress(content.getSource())
                .destination(d -> d.toAddresses(content.getToEmail()))
                .build();
            
            
            // Send the email
            SendEmailResponse response = sesV2Client.sendEmail(request);
            log.debug("Successfully Sent Email to {} with Subject {}",
                String.join(", ", content.getToEmail()),
                content.getSubject());
            
            return EmailSendResult.builder()
                .messageId(response.messageId())
                .emailAddress(Strings.nullToEmpty(String.join(",", content.getToEmail())))
                .emailRequest(content)
                .build();
            
        } catch (Exception e) {
            log.error("Failed to send email :", e);
            return EmailSendResult.builder()
                .emailAddress(Strings.nullToEmpty(String.join(",", content.getToEmail())))
                .emailRequest(content)
                .exception(e)
                .build();
        }
    }
    
    private MimeMessage createRawEmailRequest(EmailRequest content, Map<String,Object> vars) throws IOException, MessagingException {
        // define body and attachment
        MimeMessage message = isEmailConfigAndHtmlPreferenceTrue(vars)
            ? createMessageBodyRemoveNestedTags(content, vars)
            : createMessageBody(content, vars);
        
        String replyToAddress = getReplyToAddress(vars);
        if (!Strings.isNullOrEmpty(replyToAddress)) {
            message.setReplyTo(new javax.mail.Address[] {new InternetAddress(replyToAddress)});
        }
        
        return message;
    }

    private boolean isEmailConfigAndHtmlPreferenceTrue(Map<String,Object> vars){
        boolean retValue = false;
        if(vars != null){
            boolean emailConfigFlag = ((Boolean)vars.getOrDefault(REMOVE_NESTED_EMAIL_TAG, false)).booleanValue();
            boolean isIncludeHTMLAttachment = ((Boolean) vars.getOrDefault("IsIncludeHTMLAttachment",false)).booleanValue();
            retValue = emailConfigFlag && isIncludeHTMLAttachment;
        }
        return retValue;
    }

    /**
     * This creates a MimeMessage which supports
     * 1. plain text as message body &
     * 2. HTML attachments
     *
     * Generally,
     * a) If we want to send just text and Attachment, we use Content-Type as multipart/mixed.
     *
     * mime -- multipart/mixed --text
     *                         |--attachment
     * The email agent will show the message serially - one after another
     *
     * @param content
     * @param vars
     * @return
     * @throws MessagingException
     */
    private MimeMessage createMessageBodyRemoveNestedTags(EmailRequest content, Map<String, Object> vars) throws MessagingException{
        Session session = Session.getDefaultInstance(new Properties());

        MimeMessage message = new MimeMessage(session);
        message.setFrom(new InternetAddress(content.getSource()));
        message.setSubject(content.getSubject(), "UTF-8");

        // create Body parts for text/plain content and attachment
        MimeBodyPart textPart = new MimeBodyPart();
        if(content.getContentText() != null){
            textPart.setContent(content.getContentText(), "text/plain; charset=UTF-8");
        }

        // create the BodyPart for the attachment
        MimeBodyPart attachmentPart = new MimeBodyPart();
        if(!Strings.isNullOrEmpty(content.getContentHtml())){
            if(vars != null){
                String inttraReferenceNumber = (String) vars.get("InttraReference");
                ByteArrayDataSource source = new ByteArrayDataSource(content.getContentHtml().getBytes(StandardCharsets.UTF_8), "text/html; charset=UTF-8");
                attachmentPart.setDataHandler(new DataHandler(source));
                attachmentPart.setFileName("INTTRA_BKG_"+inttraReferenceNumber+".html");
                attachmentPart.setDisposition(BodyPart.ATTACHMENT);
            }
        }
        MimeMultipart mixed = new MimeMultipart("mixed"); // Mime Content-Type is multipart/mixed
        mixed.addBodyPart(textPart);
        mixed.addBodyPart(attachmentPart);
        message.setContent(mixed);
        return message;

        /** For reference only, the other possible structures are mentioned as below
         * i) If we want to send a pretty HTML message, it is customary to include both a plaintext
         * version and an HTML version. The recipient can then read the message even if the email reader
         * does not support HTML.
         * In this case we need to use multipart/alternative.
         *
         * mime -- multipart/alternative --text/plain
         *                               |--text/html
         *
         * ii) And, if we want to send both text and html version as well an attachment,
         * we have to use the following structure.
         *
         * mime --> multipart/mixed --- multipart/alternative --- text/plain
         *                           |                          |-- text/html
         *                           |-- attachment
         *
         * The attachment is going to be displayed serially after the body as it is next in
         * the main level of multipart/mixed.
         *
         */
    }

    /**
     * The method implementation uses the following structure
     * mime --> multipart/mixed -- multipart/alternative -- text/plain
     *                                                    |-- text/html
     *                                                    |-- attachment
     * Notice the Attachment is nested under the multipart/alternative part instead of being directly
     * under the multipart/mixed part.
     *
     * This caused problem in the way email messages with HTML attachments are processed by some
     * client since it was different from the way Core (legacy booking) was producing emails with HTML
     * attachments.
     *
     * Core (legacy booking) was creating the email messages without the nested tags with
     * the attachment directly under multipart/mixed
     *
     * @See #createMessageBodyRemoveNestedTags
     * @param content
     * @param vars
     * @return
     * @throws MessagingException
     */
    private MimeMessage createMessageBody(EmailRequest content, Map<String,Object> vars) throws MessagingException {
        Session session = Session.getDefaultInstance(new Properties());
        MimeMessage message = new MimeMessage(session);
        MimeMultipart mixed = new MimeMultipart("mixed");
        message.setContent(mixed);

        //from
        message.setFrom(new InternetAddress(content.getSource()));

        // subject
        message.setSubject(content.getSubject(), "UTF-8");

        // content wrapper
        MimeBodyPart wrap = new MimeBodyPart();
        MimeMultipart messageBody = new MimeMultipart("alternative");
        if (content.getContentText() != null) {
            MimeBodyPart textPart = new MimeBodyPart();
            textPart.setContent(content.getContentText(), "text/plain; charset=UTF-8");
            messageBody.addBodyPart(textPart);

        }
        if (content.getContentHtml() != null) {
            MimeBodyPart htmlPart = new MimeBodyPart();
            htmlPart.setContent(content.getContentHtml(), "text/html; charset=UTF-8");
            if(StringUtils.isNotEmpty(content.getContentHtml())) {
                if(vars != null){
                    Boolean isIncludeHTMLAttachment = (Boolean) vars.getOrDefault("IsIncludeHTMLAttachment",false);
                    if(isIncludeHTMLAttachment){
                        String inttraReferenceNumber = (String) vars.get("InttraReference");
                        ByteArrayDataSource source = new ByteArrayDataSource(content.getContentHtml().getBytes(StandardCharsets.UTF_8), "text/html; charset=UTF-8");
                        htmlPart.setDataHandler(new DataHandler(source));
                        htmlPart.setFileName("INTTRA_BKG_"+inttraReferenceNumber+".html");
                    }
                }

            }
            messageBody.addBodyPart(htmlPart);
        }

        addAttachment(vars, messageBody);

        wrap.setContent(messageBody);
        mixed.addBodyPart(wrap);
        return message;
    }

    /**
     * To add an attachment to the email based on the presence of
     * keys hasAttachment,attachmentType,attachmentStream,fileName
     * @param vars
     * @param messageBody
     */
    private static void addAttachment(Map<String, Object> vars, MimeMultipart messageBody) {
        if((boolean) vars.getOrDefault(EmailContants.HAS_ATTACHMENT,false)) {
            MimeBodyPart attachment = new MimeBodyPart();
            try {
                String attachmentType = ((String) vars.getOrDefault(EmailContants.ATTACHMENT_TYPE,"txt"));
                EmailAttachmentType emailAttachmentType = EmailAttachmentType.fromValue(attachmentType);
                DataSource source = new ByteArrayDataSource((byte[]) vars.getOrDefault(EmailContants.ATTACHMENT_STREAM,null),emailAttachmentType.getContentType() );
                attachment.setDataHandler(new DataHandler(source));
                attachment.setFileName((String) vars.getOrDefault(EmailContants.FILE_NAME, emailAttachmentType.getDefaultFileName()));
                messageBody.addBodyPart(attachment);
            } catch (MessagingException e) {
                log.error("Error while attaching content to email",e);
            }
        }
    }

    /**
     * Get ReplyToAddress
     * @param vars
     * @return
     */
    private String getReplyToAddress(Map<String, Object> vars) {
        return vars != null ? (String)vars.getOrDefault(EmailContants.REPLY_TO_ADDRESS,null) : null;
    }
}
