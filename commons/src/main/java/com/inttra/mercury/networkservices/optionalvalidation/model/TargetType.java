package com.inttra.mercury.networkservices.optionalvalidation.model;

/**
 * Enumeration defining target types for validation conditions.
 * Represents different business entities and fields that can be targeted
 * by validation rules within the Mercury platform modules.
 */
public enum TargetType {
    PLACE_OF_RECEIPT,
    PLACE_OF_DELIVERY,
    PORT_OF_DISCHARGE,
    PORT_OF_LOAD,
    SUBMITTER,
    SUBMITTER_LOCATION,
    BOOKER,
    CHANNEL,
    PARTY_ROLE,
    BOOKING_STATE,
    OOG_HEIGHT,
    OOG_LENGTH,
    OOG_WIDTH,
    CONTAINER_TYPE;
}
