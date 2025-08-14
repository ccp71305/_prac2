package com.inttra.mercury.networkservices.optionalvalidation.model;

/**
 * Enumeration defining comparison operators for validation conditions.
 * Represents different types of comparison operations that can be applied
 * when evaluating validation rule conditions against target values.
 */
public enum Operator {
    IN, NOT_IN, EQ, NOT_EQ, STARTS_WITH, CONTAINS, LESS_THAN, GREATER_THAN, LESS_THAN_OR_EQUAL, GREATER_THAN_OR_EQUAL
}
