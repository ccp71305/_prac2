package com.inttra.mercury.networkservices.subscription.model;


import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.google.common.base.Strings;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Subscription model representing subscription configurations for various modules in the Mercury platform.
 * Contains comprehensive subscription information including conditions, actions, preferences, and customizations
 * used for automated processing and notification delivery across different business modules.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class Subscription {

    private String hashKey;

    private Integer inttraCompanyId;

    private String ediId;

    private String ftpId;

    private ModuleType moduleType;

    private String name;

    private String groupName;

    private Integer priority;

    private List<Condition> conditions;

    private ConditionOperator conditionOperator;

    private List<Action> actions;

    private Map<String, String> preferences;

    private Boolean activeFlag;

    private List<Customization> customizations;

    private Map<String, String> readOnlyConfigurations;

    private List<String> ediIdDescription;

    private List<String> aperakEdiIdDescription;

    @JsonIgnore
    public List<Action> getEmailActions(){
        return  actions.stream()
                .filter(action -> action.getActionType().equals(ActionType.EMAIL))
                .collect(Collectors.toList());
    }


    @JsonIgnore
    public List<Action> getErrorEmailActions(){
        return  actions.stream()
                .filter(action -> action.getActionType().equals(ActionType.ERROR_EMAIL))
                .collect(Collectors.toList());
    }

    @JsonIgnore
    public SubscriptionIdentifierType getSubscriptionIdentifier() {
        if(this.inttraCompanyId != null && this.inttraCompanyId > 0) {
            return SubscriptionIdentifierType.INTTRACompanyId;
        }

        if(!Strings.isNullOrEmpty(this.ediId)) {
            return SubscriptionIdentifierType.EdiId;
        }

        if(!Strings.isNullOrEmpty(this.ftpId)) {
            return SubscriptionIdentifierType.FtpId;
        }

        return SubscriptionIdentifierType.INTTRACompanyId; //Default to INTTRACompanyId
    }


    @JsonIgnore
    public String getFirstContextCode() {
        if(this.conditions != null) {
            return this.conditions.stream().filter(Objects::nonNull).filter(condition -> TargetType.CONTEXT_CODE.equals(condition.getTargetType()))
                    .map(Condition::getValues).flatMap(List::stream).findFirst().orElse(null);
        }
        return null;
    }

    @JsonIgnore
    public List<Action> getAperakWatermillActions(){
        return  actions.stream()
                .filter(action -> action.getActionType().equals(ActionType.APERAK_WATERMILL))
                .collect(Collectors.toList());
    }


    @JsonIgnore
    public List<Action> getWatermillActions(){
        return  actions.stream()
                .filter(action -> action.getActionType().equals(ActionType.EDI_WATERMILL))
                .collect(Collectors.toList());
    }

    @JsonIgnore
    public List<Action> getWebhookActions(){
        return  actions.stream()
                .filter(action -> action.getActionType().equals(ActionType.WEBHOOK))
                .collect(Collectors.toList());
    }

    @JsonIgnore
    public List<Action> getEDIIDActions(){
        return  actions.stream()
                .filter(action -> action.getActionType().equals(ActionType.EDI))
                .collect(Collectors.toList());
    }

    @JsonIgnore
    public List<Action> getAPERAKEDIIDActions(){
        return  actions.stream()
                .filter(action -> action.getActionType().equals(ActionType.APERAK_EDI))
                .collect(Collectors.toList());
    }

    @JsonIgnore
    public List<String> getEmails(){
        return  actions.stream()
                .filter(action -> action.getActionType().equals(ActionType.EMAIL))
                .map(Action::getRefId)
                .collect(Collectors.toList());
    }

    @JsonIgnore
    public List<String> getErrorEmail(){
        return  actions.stream()
                .filter(action -> action.getActionType().equals(ActionType.ERROR_EMAIL))
                .map(Action::getRefId)
                .collect(Collectors.toList());
    }

}
