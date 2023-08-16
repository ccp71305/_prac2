package com.inttra.mercury.controller;

import com.google.common.base.Strings;
import com.inttra.mercury.resources.util.HttpHeaderEnum;
import com.inttra.mercury.resources.util.LanguageMapper;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Locale;
import java.util.UUID;

/**
 * Helper methods for common ExceptionMapper logic
 *
 */
public class ExceptionMapperHelper {

    public static final Locale extractRequestLocale(HttpServletRequest httpServletRequest) {
        String languageHeader = httpServletRequest.getHeader(HttpHeaderEnum.ACCEPT_LANGUAGE.
                getAttribute());
        Locale locale = Locale.ENGLISH;
        if (languageHeader != null) {
            Locale headerLocale = LanguageMapper.getLocale(languageHeader);
            if (null != headerLocale) {
                locale = headerLocale;
            }
        }
        return locale;
    }

    public static final String extractRequestId(HttpServletRequest httpServletRequest) {
        Object xRequestIdHeaderAttribute = httpServletRequest.getAttribute(
                HttpHeaderEnum.X_REQUEST_ID.getAttribute());
        if (xRequestIdHeaderAttribute == null) {
            xRequestIdHeaderAttribute = UUID.randomUUID();
        }
        return xRequestIdHeaderAttribute.toString();
    }

    public static final String extractUri(HttpServletRequest httpServletRequest) {
        String uri = httpServletRequest.getRequestURI();
        if (Strings.isNullOrEmpty(uri)) {
            uri = "NO URI FOUND";
        }
        return uri;
    }
}
