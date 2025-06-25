package com.inttra.mercury.cloudsdk.notification.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@EqualsAndHashCode
@ToString
@JsonInclude(JsonInclude.Include.NON_NULL)
public final class Annotation {
    
    private final String type;
    
    private final String code;
    
    private final String value;
    
    @JsonCreator
    public Annotation(@JsonProperty("type") String type,
                      @JsonProperty("code") String code,
                      @JsonProperty("value") String value) {
        this.type = type;
        this.code = code;
        this.value = value;
    }
    
    public String getType() {
        return type;
    }
    
    public String getCode() {
        return code;
    }
    
    public String getValue() {
        return value;
    }
    
}
