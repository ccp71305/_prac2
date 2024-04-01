package com.inttra.mercury.resources.util;

import lombok.Generated;

/**
 * enum holding http headers
 *
 */
@Generated
public enum HttpHeaderEnum {

    X_APP_AUTHORIZATION("x-App-Authorization"),
    AUTHORIZATION("Authorization"),
    ORIGIN("Origin"),
    ACCEPT_LANGUAGE("Accept-Language"),
    ACCEPT("Accept"),
    CONTENT_TYPE("Content-Type"),
    CONTENT_LENGTH("Content-Length"),
    HOST("Host"),
    DATE("Date"),
    DATA_TYPE_VALUE_JSON("application/json"),
    OAUTH_TYPE_ID("oauth"),
    BEARER_TYPE_ID("bearer"),
    X_REQUEST_ID("x-request-id"),
    X_REQUEST_TIME("x-request-start-time"),
    X_REQUEST_SERVICE_ID("x-request-service-id"),
    X_REQUEST_SERVICE_TIME("x-request-service-time");

    private final String attribute;

    private HttpHeaderEnum(String attribute) {
        this.attribute = attribute;
    }

    public String getAttribute() {
        return attribute;
    }
}
