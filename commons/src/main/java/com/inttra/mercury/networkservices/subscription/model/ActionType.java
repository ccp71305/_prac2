package com.inttra.mercury.networkservices.subscription.model;

import lombok.AllArgsConstructor;

/**
 * ActionType enumeration representing different types of actions that can be executed
 * within subscription configurations. Defines the various action types including
 * notifications, data transmissions, and integration mechanisms.
 */
@AllArgsConstructor
public enum ActionType {
    EMAIL,
    EDI,
    ERROR_EMAIL,
    APERAK_EDI,
    WEBHOOK,
    SQS,
    EDI_WEBHOOK,
    APERAK_WATERMILL,
    EDI_WATERMILL;
}
