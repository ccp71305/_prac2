package com.inttra.mercury.log;

import lombok.Generated;

@Generated
public enum MDC_TAG {
    ID("ID"),
    USER("USER"),
    COMPANY("COMPANY");
    
    private String value;
    MDC_TAG(String value) {
        this.value = value;
    }
    public String getValue() {
        return this.value;
    }
}