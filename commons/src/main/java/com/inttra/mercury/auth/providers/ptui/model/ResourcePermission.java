package com.inttra.mercury.auth.providers.ptui.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

/**
 * WARN: do not change field name, name is associated with json name
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ResourcePermission {
    private String resourceId;
    private List<PermissionScope> permissionScopeList;
    private List<String> permissionIdList;
}
