package com.inttra.mercury.auth.providers.ptui.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class Content {
    private UserDetails userInfo;
    private String currentUserId;
    private String sessionKey;
    private UserAccess userAccess;
}
