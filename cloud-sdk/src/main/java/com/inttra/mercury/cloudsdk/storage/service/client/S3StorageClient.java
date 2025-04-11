package com.inttra.mercury.cloudsdk.storage.service.client;

import com.inttra.mercury.cloudsdk.storage.service.StorageClient;
import com.inttra.mercury.cloudsdk.storage.service.StorageObject;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.ListBucketsResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Object;
import software.amazon.awssdk.services.s3.model.Bucket;

import java.io.File;
import java.io.InputStream;
import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The client implementation encapsulates the AWS S3 SDK client and provides a simplified interface 
 * for storage operations.
 */
public class S3StorageClient implements StorageClient {
    private final S3Client s3Client;
    
    public S3StorageClient(S3Client s3Client) {
        this.s3Client = s3Client;
    }
    
    @Override
    public void createBucket(String bucketName) {
        s3Client.createBucket(CreateBucketRequest.builder()
            .bucket(bucketName)
            .build());
    }
    
    @Override
    public void deleteBucket(String bucketName) {
        
    }
    
    @Override
    public List<String> listBuckets() {
        ListBucketsResponse response = s3Client.listBuckets();
        return response.buckets().stream()
            .map(Bucket::name)
            .collect(Collectors.toList());
    }
    
    @Override
    public boolean bucketExists(String bucketName) {
        return false;
    }
    
    @Override
    public void putObject(String bucketName, String key, byte[] content) {
        s3Client.putObject(PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build(),
            RequestBody.fromBytes(content));
    }
    
    
    @Override
    public StorageObject getObject(String bucketName, String key) {
        ResponseBytes<GetObjectResponse> objectContent = s3Client.getObjectAsBytes(
            GetObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build());
        
        HeadObjectResponse headObjectResponse = s3Client.headObject(
            HeadObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build());
        
        return new S3StorageObject(
            S3Object.builder()
                .key(key)
                .size(headObjectResponse.contentLength())
                .eTag(headObjectResponse.eTag())
                .lastModified(headObjectResponse.lastModified())
                .build(),
            objectContent);
    }
    
    // Other method implementations...
    
    @Override
    public void putObject(String bucketName, String key, InputStream content, long contentLength) {
        
    }
    
    @Override
    public void putObject(String bucketName, String key, File file) {
        
    }
    
    @Override
    public void deleteObject(String bucketName, String key) {
        
    }
    
    @Override
    public List<StorageObject> listObjects(String bucketName) {
        return null;
    }
    
    @Override
    public List<StorageObject> listObjects(String bucketName, String prefix) {
        return null;
    }
    
    @Override
    public boolean objectExists(String bucketName, String key) {
        return false;
    }
    
    @Override
    public String generatePresignedUrl(String bucketName, String key, Duration expiration) {
        return null;
    }
    
}