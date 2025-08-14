package com.inttra.mercury.networkservices.subscription.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Condition model representing filter criteria for subscription processing.
 * Defines conditions that must be met for subscription actions to be triggered,
 * including target types, operators, value types, and specific values to match.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class Condition {
    private TargetType targetType;
    private Operator operator;
    private ValueType valueType;
    private List<String> values;
}
