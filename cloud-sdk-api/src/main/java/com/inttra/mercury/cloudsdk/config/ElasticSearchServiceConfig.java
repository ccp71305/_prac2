package com.inttra.mercury.cloudsdk.config;

public interface ElasticSearchServiceConfig {
    String getEndpointUrl();

    String getRegion();

    String getService();
    
    /**
     * Optional, a username to use when connecting to an Elasticsearch server that
     * supports username/password authentication.
     */
    String getUsername();
    
    /**
     * Optional, a password to use when connecting to an Elasticsearch server that
     * supports username/password authentication.
     */
    String getPassword();
    
    /**
     * Socket connect timeout in milliseconds. Defaults to 3000 in ElasticSearchServiceConfig.
     */
    int getConnTimeoutMillis();

    /**
     * Socket read timeout in milliseconds. Defaults to 3000 in ElasticSearchServiceConfig.
     */
    int getReadTimeoutMillis();
    
    /**
     * Number of times to retry. Defaults to 3 in ElasticSearchServiceConfig.
     */
    int getMaxRetries();
    
}
