package com.inttra.mercury.networkservices.subscription.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Additional parameters needed for an action will be a part of Action Parameters
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ActionParameter {
    private ActionParameterType actionParameterType;
    private String name;
    private String value;
}
