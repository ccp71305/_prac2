package com.inttra.mercury.messaging.logging;

import com.google.inject.Singleton;
import com.inttra.mercury.messaging.model.Annotations;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

@Singleton
@Slf4j
public class ErrorHelper{
    public static final String ERROR = "error";
    public static Annotations createAnnotations(final Exception e, final String componentName) {
        return createAnnotations(e, null, "/exception/" + componentName);
    }

    public static Annotations createAnnotations(Exception ex, Map<Class, String> exceptionCodes, String defaultCode) {
        final Annotations annotations = new Annotations();
        String errorCode = (exceptionCodes != null)
                ? exceptionCodes.getOrDefault(ex.getClass(), defaultCode)
                : defaultCode;
        annotations.addAnnotations(ERROR, errorCode, ex.getMessage());
        return annotations;
    }

}
