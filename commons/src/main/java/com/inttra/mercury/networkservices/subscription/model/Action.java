package com.inttra.mercury.networkservices.subscription.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Action model representing executable actions within subscription configurations.
 * Defines specific actions to be performed when subscription conditions are met,
 * including email notifications, EDI transmissions, and webhook calls.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class Action {
    private ActionType actionType;
    private String refId;
    private String ediId;
    private String envelope;
    private List<ActionParameter> actionParameters;
    private Boolean secure;


    @JsonIgnore
    public List<String> getHeaders() {
        if (null != actionParameters ) {
            return actionParameters.stream()
                    .filter(item -> item.getActionParameterType().equals(ActionParameterType.HEADER))
                    .map(ActionParameter::getName)
                    .collect(Collectors.toList());
        }

        return Collections.emptyList();
    }

    @JsonIgnore
    public List<String> getParameters() {
        if (null != actionParameters ) {
            return actionParameters.stream()
                    .filter(item -> item.getActionParameterType().equals(ActionParameterType.PARAMETER))
                    .map(ActionParameter::getName)
                    .collect(Collectors.toList());
        }

        return Collections.emptyList();
    }

}
