package com.inttra.mercury.cloudsdk.storage.service;

import java.io.InputStream;
import java.time.Instant;
import java.util.Map;

/**
 * This interface represents an object stored in the storage system, abstracting away 
 * S3-specific details while providing access to essential object properties.
 */
public interface StorageObject {
    String getKey();
    long getSize();
    String getETag();
    Instant getLastModified();
    Map<String, String> getMetadata();
    InputStream getContent();
    String getContentType();
}