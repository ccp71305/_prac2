package com.inttra.mercury.auth.providers.ptui.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserAccess {
    @JsonProperty(value = "bkActSubscription")
    private Boolean bkActSubscription;

    @JsonProperty(value = "bK2ServiceSubscription")
    private Boolean bK2ServiceSubscription;

    @JsonProperty(value = "userRoles")
    private List<String> userRoles;

    @JsonProperty(value = "resourcePermissions")
    private List<ResourcePermission> resourcePermissions;
}
