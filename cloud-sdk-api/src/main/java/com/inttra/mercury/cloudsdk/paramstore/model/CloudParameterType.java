package com.inttra.mercury.cloudsdk.paramstore.model;

/**
 * Enum representing the types of parameters supported by the cloud parameter store.
 */
public enum CloudParameterType {
    STRING,
    STRING_LIST,
    SECURE_STRING,
    UNKNOWN_TO_SDK_VERSION,
    UNKNOWN;
}
