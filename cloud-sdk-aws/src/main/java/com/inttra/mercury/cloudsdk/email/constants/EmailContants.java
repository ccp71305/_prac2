package com.inttra.mercury.cloudsdk.email.constants;

/**
 * Interface containing constants used for email-related operations.
 *
 * <p>This interface defines various constants for attachment types, media types,
 * file names, and other email-related attributes. These constants are used
 * throughout the application to ensure consistency and avoid hardcoding
 * string values.</p>
 *
 * <p>Key constants include:</p>
 * <ul>
 *   <li>Attachment types and their corresponding media types (e.g., XLSX, PDF, ZIP).</li>
 *   <li>File names for default attachments.</li>
 *   <li>Attributes for email metadata such as source email and reply-to address.</li>
 *   <li>Error messages for validation (e.g., AWS SES configuration validation).</li>
 * </ul>
 *
 * <p>Usage:</p>
 * <pre>
 * String attachmentType = EmailContants.TYPE_PDF;
 * String fileName = EmailContants.ATTACHMENT_PDF;
 * </pre>
 */
public interface EmailContants {

    String HAS_ATTACHMENT = "hasAttachment";
    String ATTACHMENT_TYPE = "attachmentType";

    // Excel Media types
    String XLSX = "xlsx";
    String TYPE_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    String ATTACHMENT_XLSX = "Attachment.xlsx";
    String TYPE_CSV = "text/csv";
    String ATTACHMENT_CSV = "Attachment.csv";

    // Text media types
    String TXT = "txt";
    String TEXT_PLAIN = "text/plain";
    String ATTACHMENT_TXT = "Attachment.txt";

    // Zip media types
    String ZIP = "zip";
    String TYPE_ZIP = "application/zip";
    String ATTACHMENT_ZIP = "Attachment.zip";


    // PDF media types
    String PDF = "pdf";
    String TYPE_PDF = "application/pdf";
    String ATTACHMENT_PDF = "Attachment.pdf";


    // DOC media types
    String DOC = "doc";
    String TYPE_DOC = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    String ATTACHMENT_DOC = "Attachment.docx";

    // DOCX media types
    String DOCX = "docx";
    String TYPE_DOCX = "application/msword";
    String ATTACHMENT_DOCX = "Attachment.doc";

    String ATTACHMENT_STREAM = "attachmentStream";
    String FILE_NAME = "fileName";
    String USER_FULL_NAME = "userFullName";

    String PREFERRED_LANGUAGE = "preferredLanguage";

    String SOURCE_EMAIL = "sourceEmail";

    String REPLY_TO_ADDRESS = "replyToAddress";
    
    String AWS_SES_CONFIG_MUST_NOT_BE_NULL = "AwsSesConfig must not be null";
}
