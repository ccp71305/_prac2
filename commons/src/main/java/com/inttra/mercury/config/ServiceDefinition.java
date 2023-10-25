package com.inttra.mercury.config;

import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@Data
@NoArgsConstructor
public class ServiceDefinition {

    @NotNull
    private String name;
    @NotNull
    private String uri;
    
    private String clientId;
    
    private String clientSecret;

    private Integer retryCount;

    public ServiceDefinition(String name, String uri) {
    	this.name = name;
    	this.uri = uri;
    }
}
