package com.inttra.mercury.cloudsdk.storage.service.client;

import com.inttra.mercury.cloudsdk.storage.service.StorageObject;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.io.InputStream;
import java.time.Instant;
import java.util.Collections;
import java.util.Map;

/**
 * The implementation wraps the S3 object and its content
 */
public class S3StorageObject implements StorageObject {
    private final S3Object s3Object;
    private final ResponseBytes<GetObjectResponse> objectContent;
    
    public S3StorageObject(S3Object s3Object, ResponseBytes<GetObjectResponse> objectContent) {
        this.s3Object = s3Object;
        this.objectContent = objectContent;
    }
    
    @Override
    public String getKey() {
        return s3Object.key();
    }
    
    @Override
    public long getSize() {
        return s3Object.size();
    }
    
    @Override
    public String getETag() {
        return s3Object.eTag();
    }
    
    @Override
    public Instant getLastModified() {
        return s3Object.lastModified();
    }
    
    @Override
    public Map<String, String> getMetadata() {
        return objectContent != null ? objectContent.response().metadata() : Collections.emptyMap();
    }
    
    @Override
    public InputStream getContent() {
        return objectContent != null ? objectContent.asInputStream() : null;
    }
    
    @Override
    public String getContentType() {
        return objectContent != null ? objectContent.response().contentType() : null;
    }
}
