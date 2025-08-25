package com.inttra.mercury.networkservices.optionalvalidation.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents an optional validation rule configuration for business logic validation.
 * This model contains rule definitions including conditions, parameters, and metadata
 * used to implement dynamic validation logic across different modules in the Mercury platform.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class OptionalValidation {

    private String hashKey;

    private Integer inttraCompanyId;

    private ModuleType moduleType;

    private String ruleName;

    private Integer version;

    @Builder.Default
    private List<Condition> conditions = new ArrayList<Condition>();

    private ConditionOperator conditionOperator;

    private RuleParameters ruleParameters;

    private Boolean activeFlag;
    
    private String validationType;
}
