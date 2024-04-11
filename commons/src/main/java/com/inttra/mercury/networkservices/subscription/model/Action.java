package com.inttra.mercury.networkservices.subscription.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Action {
    private ActionType actionType;
    private String refId;
    private List<ActionParameter> actionParameters;
    private String ediId;
    private String envelope;
    private Boolean secure;

    public Action(ActionType actionType, String refId, List<ActionParameter> actionParameters, Boolean secure) {
        this.actionType = actionType;
        this.refId = refId;
        this.actionParameters = actionParameters;
        this.secure = secure;
    }
}
