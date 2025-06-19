package com.inttra.mercury.cloudsdk.email.constants;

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
}
