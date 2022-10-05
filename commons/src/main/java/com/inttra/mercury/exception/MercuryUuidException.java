package com.inttra.mercury.exception;

import java.util.Enumeration;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.UUID;

/**
 * Root exception class for mercury containing UUID for tracking of exceptions
 * across distributed requests
 *
 */
public class MercuryUuidException extends RuntimeException {

    private final String i18nResource = "i18n/messages";
    private ResourceBundle messages;
    protected UUID interruptionId;
    protected int errorCode = 0;
    protected String errorMessage = "An error has occurred. Please try again.";

    public MercuryUuidException() {
        this.interruptionId = UUID.randomUUID();
    }

    public MercuryUuidException(UUID interruptionId) {
        if(null == interruptionId) {
            interruptionId = UUID.randomUUID();
        }
        this.interruptionId = interruptionId;
    }
    
    public MercuryUuidException(int errorCode, String errorMessage) {
        this.interruptionId = UUID.randomUUID();
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
    }
    
    public UUID getInterruptionId() {
        return interruptionId;
    }
    
    public int getErrorCode() {
        return errorCode;
    }
    
    public String getErrorMessage() {
        return errorMessage;
    }
    
    public String getLocalizedMessage(Locale locale) {
        messages = ResourceBundle.getBundle(i18nResource, locale);
        if (null != messages) {
            Enumeration<String> keys = messages.getKeys();
            if (null != keys) {
                String errorCodeString = String.valueOf(errorCode);
                while (keys.hasMoreElements()) {
                    if (keys.nextElement().equals(errorCodeString)) {
                        return messages.getString(errorCodeString);
                    }
                }
            }
        }
        return errorMessage;
    }
}
