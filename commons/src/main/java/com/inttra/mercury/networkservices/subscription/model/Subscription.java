package com.inttra.mercury.networkservices.subscription.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.inttra.mercury.condition.Condition;
import com.inttra.mercury.condition.ConditionOperator;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Subscription {
    private String hashKey;
    private Integer inttraCompanyId;
    private String ediId;
    private String moduleType;
    private String name;
    private String groupName;
    private String contextCode;
    private Integer priority;
    private List<Condition> conditions;
    private ConditionOperator conditionOperator;
    private List<Action> actions;
    private Map<String, String> preferences;
    private Boolean activeFlag;
    private List<Customization> customizations;
    private Map<String, String> readOnlyConfigurations;

    @JsonIgnore
    public List<Action> getEDIActions(){
        return getFilteredAction(ActionType.EDI);
    }

    @JsonIgnore
    public List<Action> getEDIAndSQSActions(){
        return actions.stream()
                .filter(action -> (action.getActionType().equals(ActionType.EDI) ||action.getActionType().equals(ActionType.EDI_WEBHOOK) ||action.getActionType().equals(ActionType.SQS)))
                .collect(Collectors.toList());
    }

    public List<Action> getEmailActions(){
        return getFilteredAction(ActionType.EMAIL);
    }

    @JsonIgnore
    public List<Action> getErrorEmailActions(){
        return getFilteredAction(ActionType.ERROR_EMAIL);
    }

    @JsonIgnore
    public List<Action> getWebHookActions() {
        return getFilteredAction(ActionType.WEBHOOK);
    }

    @JsonIgnore
    private List<Action> getFilteredAction(ActionType actionType) {
        return (actions == null)
                ? new ArrayList<>()
                : actions.stream()
                .filter(action -> actionType == action.getActionType())
                .collect(Collectors.toList());
    }

    public Boolean getActiveFlag() {
        return activeFlag == null || activeFlag;
    }

}

