package com.inttra.mercury.networkservices.optionalvalidation.model;

/**
 * Enumeration defining charge types for validation rule parameters.
 * Represents different types of shipping charges that can be included
 * in validation rule configurations for charge-related validations.
 */
public enum ChargeType {
    Additional,
    OceanFreight,
    DestinationHaulage,
    DestinationTerminalHandling,
    OriginHaulage,
    OriginTerminalHandling,
    AllCharges;
}
