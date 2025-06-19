package com.inttra.mercury.cloudsdk.email.model;

import com.google.common.base.Strings;
import lombok.Generated;
import lombok.Getter;

import java.util.Arrays;

import static com.inttra.mercury.cloudsdk.email.constants.EmailContants.ATTACHMENT_CSV;
import static com.inttra.mercury.cloudsdk.email.constants.EmailContants.ATTACHMENT_DOC;
import static com.inttra.mercury.cloudsdk.email.constants.EmailContants.ATTACHMENT_DOCX;
import static com.inttra.mercury.cloudsdk.email.constants.EmailContants.ATTACHMENT_PDF;
import static com.inttra.mercury.cloudsdk.email.constants.EmailContants.ATTACHMENT_TXT;
import static com.inttra.mercury.cloudsdk.email.constants.EmailContants.ATTACHMENT_XLSX;
import static com.inttra.mercury.cloudsdk.email.constants.EmailContants.ATTACHMENT_ZIP;
import static com.inttra.mercury.cloudsdk.email.constants.EmailContants.TEXT_PLAIN;
import static com.inttra.mercury.cloudsdk.email.constants.EmailContants.TYPE_CSV;
import static com.inttra.mercury.cloudsdk.email.constants.EmailContants.TYPE_DOC;
import static com.inttra.mercury.cloudsdk.email.constants.EmailContants.TYPE_DOCX;
import static com.inttra.mercury.cloudsdk.email.constants.EmailContants.TYPE_PDF;
import static com.inttra.mercury.cloudsdk.email.constants.EmailContants.TYPE_XLSX;
import static com.inttra.mercury.cloudsdk.email.constants.EmailContants.TYPE_ZIP;

@Generated
public enum EmailAttachmentType {

    TXT(TEXT_PLAIN, ATTACHMENT_TXT),
    XLSX(TYPE_XLSX, ATTACHMENT_XLSX),
    PDF(TYPE_PDF, ATTACHMENT_PDF),
    ZIP(TYPE_ZIP, ATTACHMENT_ZIP),
    DOC(TYPE_DOC, ATTACHMENT_DOC),
    DOCX(TYPE_DOCX, ATTACHMENT_DOCX),
    CSV(TYPE_CSV, ATTACHMENT_CSV);

    @Getter
    private String contentType;

    @Getter
    private String defaultFileName;

    private EmailAttachmentType(String contentType, String defaultFileName) {
        this.contentType = contentType;
        this.defaultFileName = defaultFileName;
    }

    public static EmailAttachmentType fromValue(String emailAttachmentTypeStr) {
        if(Strings.isNullOrEmpty(emailAttachmentTypeStr)) {
            throw new IllegalArgumentException("Email Attachment type cannot be empty");
        }
        return Arrays.stream(EmailAttachmentType.values())
                .filter(emailAttachmentType -> emailAttachmentTypeStr.equalsIgnoreCase(emailAttachmentType.name()))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Invalid Email Attachment Type."));
    }
}
