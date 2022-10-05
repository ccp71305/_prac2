package com.inttra.mercury.auth.providers.ptui.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/**
 * WARN: do not change field name, name is associated with json name
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ResponseContent {
    private UserDetails userDetails;
    private String errorcode;
    private String errordescription;
    private String status;
    private Content content;
}
