package com.inttra.mercury.networkservices.referencedata.model;

/**
 * Package Type Code Type enumeration representing different industry standard
 * code formats used for package type identification. Supports mapping between
 * various EDI and XML standards commonly used in shipping and logistics.
 */
public enum PackageTypeCodeType {
    StandardName,
    ShortName,
    EDI,
    X12,
    Xml
}
