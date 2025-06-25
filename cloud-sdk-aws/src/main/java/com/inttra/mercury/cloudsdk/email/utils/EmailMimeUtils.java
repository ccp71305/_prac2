package com.inttra.mercury.cloudsdk.email.utils;

import com.inttra.mercury.cloudsdk.email.constants.EmailContants;
import com.inttra.mercury.cloudsdk.email.model.EmailAttachmentType;
import com.inttra.mercury.cloudsdk.email.model.EmailRequest;

import com.google.common.base.Strings;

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

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Properties;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

/**
 * Utility class for creating and managing MIME messages for email sending.
 *
 * <p>This class provides methods to construct MIME messages with various structures,
 * including support for plain text, HTML content, and file attachments. It is designed
 * to handle specific configurations and preferences for email composition, such as
 * removing nested email tags or including HTML attachments.</p>
 *
 * <p>Key features:</p>
 * <ul>
 *   <li>Creates MIME messages with customizable structures.</li>
 *   <li>Supports plain text and HTML content, as well as file attachments.</li>
 *   <li>Handles configuration flags for email composition.</li>
 *   <li>Provides utility methods for managing reply-to addresses and attachments.</li>
 * </ul>
 *
 * <p>Usage:</p>
 * <pre>
 * Map<String, Object> vars = new HashMap<>();
 * vars.put("REMOVE_NESTED_EMAIL_TAG", true);
 * vars.put("IsIncludeHTMLAttachment", true);
 * vars.put("InttraReference", "12345");
 * vars.put("REPLY_TO_ADDRESS", "reply@example.com");
 *
 * EmailRequest emailRequest = new EmailRequest();
 * emailRequest.setSource("sender@example.com");
 * emailRequest.setSubject("Subject");
 * emailRequest.setContentText("Plain text content");
 * emailRequest.setContentHtml("<h1>HTML content</h1>");
 *
 * MimeMessage message = EmailMimeUtils.createMimeMessage(emailRequest, vars);
 * </pre>
 */
@Slf4j
public class EmailMimeUtils {
    public static final String REMOVE_NESTED_EMAIL_TAG = "removeNestedEmailTag";
    
    /**
     * Creates a MimeMessage for raw email sending.
     * This method determines whether nested email tags should be removed based on the provided variables
     * and constructs the appropriate MimeMessage structure. It also sets the reply-to address if specified.
     *
     * @param content The EmailRequest object containing email details such as source, subject, text content, and HTML content.
     * @param vars    A map of variables used for customizing the email, including configuration flags and additional data.
     *                Expected keys:
     *                <ul>
     *                  <li>{@code REMOVE_NESTED_EMAIL_TAG} - Boolean flag indicating whether nested email tags should be removed.</li>
     *                  <li>{@code IsIncludeHTMLAttachment} - Boolean flag indicating whether HTML attachments should be included.</li>
     *                  <li>{@code InttraReference} - Reference number used for naming HTML attachments.</li>
     *                  <li>{@code REPLY_TO_ADDRESS} - The reply-to email address.</li>
     *                </ul>
     * @return        A MimeMessage object ready for sending via AWS SES.
     * @throws MessagingException If there is an error while creating the MIME message.
     */
    public static MimeMessage createMimeMessage(EmailRequest content, Map<String, Object> vars) throws MessagingException {
        
        boolean useRemoveNestedTags = isEmailConfigAndHtmlPreferenceTrue(vars);
        
        // define body and attachment
        MimeMessage message = useRemoveNestedTags
            ? createMessageBodyRemoveNestedTags(content, vars)
            : createMessageBody(content, vars);
        
        String replyToAddress = getReplyToAddress(vars);
        if (replyToAddress != null) {
            message.setReplyTo(new javax.mail.Address[] {new InternetAddress(replyToAddress)});
        } else {
            message.setReplyTo(null); // Explicitly set reply-to to null as JavaMail defaults to sender address
        }
        
        return message;
    }
    
    /**
     * Determines whether both the email configuration flag and HTML attachment preference are set to true.
     * This method checks the provided map for specific keys and evaluates their boolean values.
     * It returns true only if both conditions are satisfied.
     *
     * @param vars A map containing configuration flags and preferences. Expected keys:
     *             <ul>
     *               <li>{@code REMOVE_NESTED_EMAIL_TAG} - A boolean flag indicating whether nested email tags should be removed.</li>
     *               <li>{@code IsIncludeHTMLAttachment} - A boolean flag indicating whether HTML attachments should be included.</li>
     *             </ul>
     * @return {@code true} if both flags are set to true, {@code false} otherwise.
     */
    private static boolean isEmailConfigAndHtmlPreferenceTrue(Map<String,Object> vars) {
        boolean retValue = false;
        if(vars != null){
            boolean emailConfigFlag = (Boolean) vars.getOrDefault(REMOVE_NESTED_EMAIL_TAG, false);
            boolean isIncludeHTMLAttachment = (Boolean) vars.getOrDefault("IsIncludeHTMLAttachment", false);
            retValue = emailConfigFlag && isIncludeHTMLAttachment;
        }
        return retValue;
    }
    
    /**
     * Creates a `MimeMessage` with nested tags removed for raw email sending.
     * This method constructs a MIME message with a `multipart/mixed` structure, 
     * including a plain text body and an HTML attachment. The HTML attachment 
     * is customized based on the provided variables.
     *
     * @param content The `EmailRequest` object containing email details such as 
     *                source, subject, text content, and HTML content.
     * @param vars    A map of variables used for customizing the email, such as 
     *                configuration flags and reference numbers.
     * @return        A `MimeMessage` object ready for sending via SES.
     * @throws MessagingException If there is an error while creating the MIME message.
     *
     * <p>Structure of the MIME message:</p>
     * <ul>
     *   <li>Content-Type: multipart/mixed</li>
     *   <li>Body parts:
     *     <ul>
     *       <li>Plain text content (`text/plain`)</li>
     *       <li>HTML attachment (`text/html`)</li>
     *     </ul>
     *   </li>
     * </ul>
     *
     * <p>Note: This method assumes that the HTML content is provided as an attachment 
     * and removes nested email tags based on configuration flags.</p>
     */
    private static MimeMessage createMessageBodyRemoveNestedTags(EmailRequest content, Map<String,Object> vars) throws MessagingException {
        Session session = Session.getDefaultInstance(new Properties());
        
        MimeMessage message = new MimeMessage(session);
        message.setFrom(new InternetAddress(content.getSource()));
        message.setSubject(content.getSubject(), "UTF-8");
        
        MimeMultipart mixed = new MimeMultipart("mixed"); // Mime Content-Type is multipart/mixed
        
        // Only add text part if contentText is not null
        if (content.getContentText() != null) {
            MimeBodyPart textPart = new MimeBodyPart();
            textPart.setContent(content.getContentText(), "text/plain; charset=UTF-8");
            mixed.addBodyPart(textPart);
        }
        
        // Only add attachment part if contentHtml is not empty
        if (!Strings.isNullOrEmpty(content.getContentHtml()) && vars != null) {
            MimeBodyPart attachmentPart = new MimeBodyPart();
            String inttraReferenceNumber = (String) vars.get("InttraReference");
            ByteArrayDataSource source = new ByteArrayDataSource(content.getContentHtml().getBytes(StandardCharsets.UTF_8), "text/html; charset=UTF-8");
            attachmentPart.setDataHandler(new DataHandler(source));
            attachmentPart.setFileName("INTTRA_BKG_" + inttraReferenceNumber + ".html");
            attachmentPart.setDisposition(BodyPart.ATTACHMENT);
            mixed.addBodyPart(attachmentPart);
        }
        
        // Add placeholder if no parts were added
        if (mixed.getCount() == 0) {
            MimeBodyPart placeholder = new MimeBodyPart();
            placeholder.setContent("No content provided", "text/plain; charset=UTF-8");
            mixed.addBodyPart(placeholder);
        }
        
        message.setContent(mixed);
        message.saveChanges(); // <-- Ensure headers are finalized
        return message;
        
        /** 
         * For reference only, 
         * 
         * the other possible structures are mentioned as below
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
     * Creates a MimeMessage with a multipart structure for email sending.
     * This method constructs a MIME message with a hierarchical structure that contains
     * both plain text and HTML content parts, as well as supporting optional file attachments.
     *
     * @param content The EmailRequest object containing source address, recipient addresses,
     *                subject, text content, and HTML content for the email.
     * @param vars    A map of variables used for customizing the email, including flags
     *                like "IsIncludeHTMLAttachment" and data like "InttraReference".
     * @return        A MimeMessage object ready for sending via AWS SES.
     * @throws MessagingException If there's an error creating the MIME message.
     *
     * <p>Structure of the resulting MIME message:</p>
     * <ul>
     *   <li>multipart/mixed
     *     <ul>
     *       <li>MimeBodyPart (wrap) containing:
     *         <ul>
     *           <li>multipart/alternative
     *             <ul>
     *               <li>text/plain part (when contentText exists)</li>
     *               <li>text/html part (when contentHtml exists)</li>
     *               <li>optional HTML attachment (when IsIncludeHTMLAttachment=true)</li>
     *               <li>optional other attachments (when hasAttachment=true)</li>
     *             </ul>
     *           </li>
     *         </ul>
     *       </li>
     *     </ul>
     *   </li>
     * </ul>
     * 
     * Documentation preserved from previous RawEmailSender method below :
     * 
     * The method implementation uses the following structure
     *      * mime --> multipart/mixed -- multipart/alternative -- text/plain
     *      *                                                    |-- text/html
     *      *                                                    |-- attachment
     *      * Notice the Attachment is nested under the multipart/alternative part instead of being directly
     *      * under the multipart/mixed part.
     *      *
     *      * This caused problem in the way email messages with HTML attachments are processed by some
     *      * client since it was different from the way Core (legacy booking) was producing emails with HTML
     *      * attachments.
     *      *
     *      * Core (legacy booking) was creating the email messages without the nested tags with
     *      * the attachment directly under multipart/mixed
     */
    private static MimeMessage createMessageBody(EmailRequest content, Map<String,Object> vars) throws MessagingException {
        Session session = Session.getDefaultInstance(new Properties());
        MimeMessage message = new MimeMessage(session);
        MimeMultipart mixed = new MimeMultipart("mixed");
        message.setContent(mixed);
        
        message.setFrom(new InternetAddress(content.getSource()));
        message.setSubject(content.getSubject(), "UTF-8");
        
        // content wrapper
        MimeBodyPart wrap = new MimeBodyPart();        
        MimeMultipart messageBody = new MimeMultipart("alternative");
        
        // Only add text part if contentText is not null
        if (content.getContentText() != null) {
            MimeBodyPart textPart = new MimeBodyPart();
            textPart.setContent(content.getContentText(), "text/plain; charset=UTF-8");
            messageBody.addBodyPart(textPart);
        }
        
        // Only add html part if contentHtml is not null
        if (content.getContentHtml() != null) {
            MimeBodyPart htmlPart = new MimeBodyPart();
            htmlPart.setContent(content.getContentHtml(), "text/html; charset=UTF-8");
            messageBody.addBodyPart(htmlPart);
            
            // Add HTML as attachment if requested
            if (StringUtils.isNotEmpty(content.getContentHtml()) && vars != null) {
                Boolean isIncludeHTMLAttachment = (Boolean) vars.getOrDefault("IsIncludeHTMLAttachment", false);
                if (isIncludeHTMLAttachment) {
                    String inttraReferenceNumber = (String) vars.get("InttraReference");
                    MimeBodyPart htmlAttachment = new MimeBodyPart();
                    ByteArrayDataSource source = new ByteArrayDataSource(
                        content.getContentHtml().getBytes(StandardCharsets.UTF_8),
                        "text/html; charset=UTF-8"
                    );
                    htmlAttachment.setDataHandler(new DataHandler(source));
                    htmlAttachment.setFileName("INTTRA_BKG_" + inttraReferenceNumber + ".html");
                    htmlAttachment.setDisposition(BodyPart.ATTACHMENT);
                    messageBody.addBodyPart(htmlAttachment);
                }
            }
        }
        
        addAttachment(vars, messageBody);
        
        // Add placeholder if no parts were added
        if (messageBody.getCount() == 0) {
            MimeBodyPart placeholder = new MimeBodyPart();
            placeholder.setContent("No content provided", "text/plain; charset=UTF-8");
            messageBody.addBodyPart(placeholder);
        }
        
        wrap.setContent(messageBody);
        mixed.addBodyPart(wrap);
        
        message.saveChanges(); // <-- Ensure headers are finalized
        return message;
    }
    
    /**
     * Adds an attachment to the provided MimeMultipart message body.
     * This method checks for the presence of attachment-related variables in the provided map
     * and, if found, creates a MimeBodyPart for the attachment and adds it to the message body.
     *
     * @param vars         A map containing variables related to the email, including attachment details.
     *                     Expected keys:
     *                     <ul>
     *                       <li>{@code EmailContants.HAS_ATTACHMENT} - Boolean flag indicating if an attachment exists.</li>
     *                       <li>{@code EmailContants.ATTACHMENT_TYPE} - The type of the attachment (e.g., "txt", "pdf").</li>
     *                       <li>{@code EmailContants.ATTACHMENT_STREAM} - The byte stream of the attachment content.</li>
     *                       <li>{@code EmailContants.FILE_NAME} - The name of the attachment file.</li>
     *                     </ul>
     * @param messageBody  The MimeMultipart object to which the attachment will be added.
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
     * Retrieves the reply-to address from the provided map of variables.
     * This method checks if the `REPLY_TO_ADDRESS` key exists in the map and returns its value.
     * If the key is not present or the map is null, it returns null.
     *
     * @param vars A map containing email-related variables. Expected keys:
     *             <ul>
     *               <li>{@code EmailContants.REPLY_TO_ADDRESS} - The reply-to email address.</li>
     *             </ul>
     * @return A string representing the reply-to email address, or null if not found.
     */
    private static String getReplyToAddress(Map<String, Object> vars) {
        return vars != null ? (String)vars.getOrDefault(EmailContants.REPLY_TO_ADDRESS,null) : null;
    }
}
