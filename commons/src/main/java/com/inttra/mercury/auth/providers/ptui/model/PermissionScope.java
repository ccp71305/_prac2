package com.inttra.mercury.auth.providers.ptui.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/**
 * WARN: do not change field name, name is associated with json name
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PermissionScope {
    private String permission;
    private String highestScope;
}
