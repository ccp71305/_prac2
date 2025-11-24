package com.inttra.mercury.config;

import com.google.common.base.Strings;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ServiceDefinition {

    @NotNull
    private String name;
    @NotNull
    private String uri;
    
    private String clientId;
    
    private String clientSecret;

    private Integer retryCount;

    private String preppedUri;
    
    public ServiceDefinition(String name, String uri) {
    	this.name = name;
    	this.uri = uri;
    }


    /**
     * Returns the URI with proper formatting.
     * Ensures that the URI doesn't have trailing slashes and adds a single trailing slash.
     * @return Properly formatted URI string ending with a single slash
     */
    public String getPreppedUri() {
        return Strings.nullToEmpty(uri).replaceAll("/+$", "") + "/";
    }
}
