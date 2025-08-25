package com.inttra.mercury.networkservices.subscription.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * ActionParameter model representing additional parameters required for action execution.
 * Contains parameter definitions including headers and parameters needed for
 * various action types such as webhooks, EDI transmissions, and email notifications.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class ActionParameter {
    private ActionParameterType actionParameterType;
    private String name;
    private String value;
}
