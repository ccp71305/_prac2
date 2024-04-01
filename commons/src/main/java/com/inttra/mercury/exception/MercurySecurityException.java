package com.inttra.mercury.exception;

import com.google.common.collect.ImmutableMap;
import lombok.Generated;

import java.util.UUID;

/**
 * This exception holds messages which will be mapped to 401 and 403 http responses
 *
 */
public class MercurySecurityException extends MercuryUuidException {

    @Generated
    public static enum MER_SEC_EX {

        //generic bad request
        MERCURY_RESOURCE_UNAUTHORIZED(2001, "Rest client resource unauthorized."),
        MERCURY_RESOURCE_FORBIDDEN(2002, "Rest client resource forbidden.");

        private final int errorCode;
        private final String errorMessage;
        private static final ImmutableMap<String, String> mapError;

        static {
            ImmutableMap.Builder<String, String> builder = new ImmutableMap.Builder<>();
            for (MER_SEC_EX s : MER_SEC_EX.values()) {
                builder.put(Integer.toString(s.errorCode), s.errorMessage);
            }
            mapError = builder.build();
        }

        private MER_SEC_EX(int code, String message) {
            this.errorCode = code;
            this.errorMessage = message;
        }

        public int getErrorCode() {
            return errorCode;
        }

        public String getErrorMessage() {
            return errorMessage;
        }

        public static String getErrorMessage(int errorCode) {
            String code = Integer.toString(errorCode);
            if (mapError.containsKey(code)) {
                return mapError.get(code);
            }
            return null;
        }
    }

    public MercurySecurityException(MER_SEC_EX merSecEx) {
        super();
        this.errorCode = merSecEx.getErrorCode();
        this.errorMessage = merSecEx.getErrorMessage();
    }

    public MercurySecurityException(UUID interruptionId,
            MER_SEC_EX merSecEx) {
        super(interruptionId);
        this.errorCode = merSecEx.getErrorCode();
        this.errorMessage = merSecEx.getErrorMessage();
    }
}
