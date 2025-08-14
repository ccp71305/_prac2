package com.inttra.mercury.networkservices.optionalvalidation.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Represents a validation condition with target, operator, and values.
 * This model defines individual condition elements used within optional validation rules
 * to specify criteria that must be evaluated during the validation process.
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
