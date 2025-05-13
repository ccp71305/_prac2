package com.inttra.mercury.cloudsdk.storage.api.config;

/**
 * Generic interface for HTTP clients across different cloud providers.
 * Allows for flexibility in HTTP client implementations while maintaining
 * a common contract.
 */
public interface CloudHttpClient {
    /**
     * Returns the underlying HTTP client implementation
     * @return The specific HTTP client instance
     */
    Object getUnderlyingClient();
}


