package com.inttra.mercury.cloudsdk.storage.config;

import java.time.Instant;
import java.util.Optional;

/**
 * Base interface for all cloud provider credentials
 */
public interface CredentialsProvider {
    /**
     * Checks if the credentials are valid
     * @return true if the credentials are valid
     */
    boolean isValid();
    
    /**
     * Gets the time when these credentials will expire, if applicable
     * @return Optional containing expiration time, or empty if credentials don't expire
     */
    Optional<Instant> getExpiration();
    
    String getAccessKeyId();
    String getSecretAccessKey();
    String getSessionToken();
    boolean hasSessionToken();
}

