package com.inttra.mercury.cloudsdk.storage.service.client;

import com.inttra.mercury.cloudsdk.storage.service.StorageClient;
import com.inttra.mercury.cloudsdk.storage.service.StorageObject;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

/**
 * The client implementation encapsulates the AWS S3 SDK client and provides a simplified interface 
 * for storage operations.
 */
@Slf4j
public class S3StorageClient implements StorageClient {
    private static final String SERVICE_NAME = "cloud-sdk-s3";
    private final S3Client s3Client;
    
    public S3StorageClient(S3Client s3Client) {
        this.s3Client = s3Client;
    }
    
    @Override
    public void createBucket(String bucketName) {
        if (bucketName == null || bucketName.isBlank()) {
            throw new IllegalArgumentException("Bucket name must not be null or empty");
        }

        try {
            // Check if bucket already exists
            HeadBucketRequest headRequest = HeadBucketRequest.builder()
                    .bucket(bucketName)
                    .build();

            s3Client.headBucket(headRequest);
            log.info("Bucket already exists: " + bucketName); 
            return;

        } catch (S3Exception e) {
            if (e.statusCode() != 404) {
                // Re-throw any error other than 404 (Not Found)
                throw e;
            }
        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw new RuntimeException("AWS SDK client error", e);
        } catch (Exception e) {
            log.error("Unexpected error: " + e.getMessage());
            throw new RuntimeException(e);
        }

        try {
            CreateBucketRequest createBucketRequest = CreateBucketRequest.builder()
                .bucket(bucketName)
                .build();
            
            s3Client.createBucket(createBucketRequest);
            log.info("Bucket created: " + bucketName); 

        } catch (BucketAlreadyOwnedByYouException e) {
            log.error("Bucket already owned by you: " + bucketName); 
        } catch (BucketAlreadyExistsException e) {
            // This exception occurs if the bucket exists but is owned by someone else
            log.error("Bucket name '{}' is already taken by another AWS account.", bucketName); 
            throw e;
        } catch (S3Exception e) {
            log.error("S3 error while creating bucket: " + e.awsErrorDetails().errorMessage()); 
            throw e;
        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw new RuntimeException("AWS SDK client error", e);
        } catch (Exception e) {
            log.error("Unexpected error: " + e.getMessage()); 
            throw new RuntimeException(e);
        }
    }
    
    @Override
    public void deleteBucket(String bucketName) {
        if (bucketName == null || bucketName.isBlank()) {
            throw new IllegalArgumentException("Bucket name must not be null or empty");
        }

        try {
            // Check if bucket exists
            s3Client.headBucket(HeadBucketRequest.builder().bucket(bucketName).build());
        } catch (NoSuchBucketException e) {
            log.error("Bucket with name '{}' does not exist: ", bucketName); 
            return;
        } catch (S3Exception e) {
            log.error("Error checking bucket existence: " + e.awsErrorDetails().errorMessage()); 
            throw e;
        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw new RuntimeException("AWS SDK client error", e);
        } catch (Exception e) {
            log.error("Unexpected error: " + e.getMessage());
            throw new RuntimeException(e);
        }

        try {
            // Check if the bucket is empty
            ListObjectsV2Response listResponse = s3Client.listObjectsV2(
                    ListObjectsV2Request.builder()
                            .bucket(bucketName)
                            .maxKeys(1) // Only need to check for one object
                            .build()
            );

            List<S3Object> objects = listResponse.contents();
            if (objects != null && !objects.isEmpty()) {
                throw new IllegalStateException("Bucket is not empty: " + bucketName);
            }

            // Proceed to delete the bucket
            DeleteBucketRequest deleteBucketRequest = DeleteBucketRequest.builder()
                    .bucket(bucketName)
                    .build();

            s3Client.deleteBucket(deleteBucketRequest);

            log.info("Bucket deleted successfully: " + bucketName); 

        } catch (S3Exception e) {
            log.error("S3 error during bucket deletion: " + e.awsErrorDetails().errorMessage()); 
            throw e;
        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw new RuntimeException("AWS SDK client error", e);      
        } catch (Exception e) {
            log.error("Unexpected error: " + e.getMessage()); 
            throw new RuntimeException(e);
        }
    }
    
    @Override
    public List<String> listBuckets() {
        try {
            ListBucketsResponse response = s3Client.listBuckets();
            return response.buckets().stream()
                    .map(Bucket::name)
                    .collect(Collectors.toList());
        }catch(S3Exception e){
            log.error("S3 error listing buckets: " + e.awsErrorDetails().errorMessage()); 
            throw e;
        }catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw new RuntimeException("AWS SDK client error", e);
        } catch (Exception e) {
            log.error("Unexpected error: " + e.getMessage());  
            throw new RuntimeException(e);
        }
    }
    
    @Override
    public List<StorageObject> listObjects(String bucketName) {
        if (bucketName == null || bucketName.isBlank()) {
            throw new IllegalArgumentException("Bucket name must not be null or empty");
        }
        
        List<StorageObject> allObjects = new ArrayList<>();
        String continuationToken = null; // for pagination, if number of objects > 1000
        
        try {
            do {
                ListObjectsV2Request.Builder requestBuilder = ListObjectsV2Request.builder()
                    .bucket(bucketName)
                    .maxKeys(1000); // max number of objects returned by S3 API 
                
                if (continuationToken != null) {
                    requestBuilder.continuationToken(continuationToken);
                }                
               
                ListObjectsV2Response response = s3Client.listObjectsV2(requestBuilder.build());
                List<S3Object> s3Objects = response.contents();
                StorageObject storageObject;
                
                for(S3Object obj : s3Objects) {
                    GetObjectRequest getReq = GetObjectRequest.builder()
                        .bucket(bucketName)
                        .key(obj.key())
                        .build();
                    
                    ResponseBytes<GetObjectResponse> objectBytes = s3Client.getObjectAsBytes(getReq);
                    storageObject =new S3StorageObject(obj, objectBytes);
                    allObjects.add(storageObject);
                }
                
                continuationToken = response.isTruncated() ? response.nextContinuationToken() : null;
                
            } while (continuationToken != null);
            
        } catch (NoSuchBucketException e) {
            log.error("Bucket does not exist: " + bucketName, e);
        } catch (S3Exception e) {
            log.error("S3 error occurred while listing objects: " + e.awsErrorDetails().errorMessage(), e);
            throw e;
        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw new RuntimeException("AWS SDK client error", e);
        } catch (Exception e) {
            log.error("Unexpected error while listing S3 objects", e);
            throw new RuntimeException(e);
        }
        log.info("Number of StorageObjects retrieved = {}", allObjects.size());
        return allObjects;
        
    }
    
    @Override
    public boolean bucketExists(String bucketName) {

        if (bucketName == null || bucketName.isBlank()) {
            throw new IllegalArgumentException("Bucket name must not be null or empty");
        }

        try {
            HeadBucketRequest headBucketRequest = HeadBucketRequest.builder()
                    .bucket(bucketName)
                    .build();

            HeadBucketResponse response = s3Client.headBucket(headBucketRequest);

            log.info("Bucket exists. Request ID: " + response.responseMetadata().requestId()); 
            return true;

        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                // Bucket does not exist
                return false;
            } else if (e.statusCode() == 403) {
                // Access denied – bucket may exist, but we don't have permission
                log.error("Access denied for bucket: " + bucketName);  
                return true; // Bucket exists but is not accessible
            } else {
                log.error("S3 error checking bucket: " + e.awsErrorDetails().errorMessage());  
                throw e;
            }
        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw new RuntimeException("AWS SDK client error", e);
        } catch (Exception e) {
            log.error("Unexpected error: " + e.getMessage()); 
            throw new RuntimeException(e);
        }
    }
    
    @Override
    public void putObject(String bucketName, String key, byte[] content) {
        if (bucketName == null || bucketName.isBlank()) {
            throw new IllegalArgumentException("Bucket name must not be null or empty.");
        }
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Key must not be null or empty.");
        }
        if (content == null || content.length == 0) {
            throw new IllegalArgumentException("Content must not be null or empty.");
        }

        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();

            PutObjectResponse response = s3Client.putObject(
                    putObjectRequest,
                    RequestBody.fromBytes(content)
            );

            log.info("Object uploaded successfully. ETag: " + response.eTag()); 

        } catch (S3Exception e) {
            log.error("AWS S3 service error '{}' while putObject for bucket='{}', key='{}'", e.awsErrorDetails().errorMessage(), bucketName, key);
            throw new RuntimeException("AWS S3 service error", e);
        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw new RuntimeException("AWS SDK client error", e);
        } catch (Exception e) {
            log.error("Unexpected error: " + e.getMessage()); 
            throw new RuntimeException(e);
        }
    }
    
    
    @Override
    public StorageObject getObject(String bucketName, String key) {
        if (bucketName == null || bucketName.isBlank()) {
            throw new IllegalArgumentException("Bucket name must not be null or empty.");
        }
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Key must not be null or empty.");
        }
        
        try {
            ResponseBytes<GetObjectResponse> objectContent = s3Client.getObjectAsBytes(
                    GetObjectRequest.builder()
                            .bucket(bucketName)
                            .key(key)
                            .build());

            log.info("Object retrieved successfully. Size: " + objectContent.asByteArray().length + " bytes"); 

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
        }catch (NoSuchKeyException e) {
            log.error("The specified key does not exist: " + key); 
            throw e;
        } catch (S3Exception e) {
            log.error("AWS S3 service error '{}' while putObject for bucket='{}', key='{}'", e.awsErrorDetails().errorMessage(), bucketName, key);
            throw new RuntimeException("AWS S3 service error", e);
        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw new RuntimeException("AWS SDK client error", e);
        } catch (Exception e) {
            log.error("Unexpected error: " + e.getMessage()); 
            throw new RuntimeException(e);
        }
    }    
        
    @Override
    public void putObject(String bucketName, String key, InputStream content, long contentLength) {
        if (bucketName == null || bucketName.isBlank()) {
            throw new IllegalArgumentException("Bucket name must not be null or empty");
        }
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Key must not be null or empty");
        }
        if (content == null) {
            throw new IllegalArgumentException("InputStream content must not be null");
        }
        
        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();

            PutObjectResponse response = s3Client.putObject(
                    putObjectRequest,
                    RequestBody.fromInputStream(content, contentLength)
            );

            log.info("Object uploaded successfully: " + response.eTag());
        } catch (S3Exception e) {
            log.error("AWS S3 service error '{}' while putObject for bucket='{}', key='{}'", e.awsErrorDetails().errorMessage(), bucketName, key);
            throw new RuntimeException("AWS S3 service error", e);
        }catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw new RuntimeException("AWS SDK client error", e);
        } catch (Exception e) {
            log.error("Unexpected error: " + e.getMessage());
            throw new RuntimeException(e);
        }
    }
    
    @Override
    public void putObject(String bucketName, String key, File file) {
        if (!file.exists() || !file.isFile()) {
            throw new IllegalArgumentException("Invalid file: " + file.getAbsolutePath());
        }

        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();

            PutObjectResponse response = s3Client.putObject(
                    putObjectRequest,
                    RequestBody.fromFile(file)
            );
            log.info("File uploaded successfully. ETag: " + response.eTag());
            
        } catch (S3Exception e) {
            log.error("AWS S3 service error '{}' while putObject for bucket='{}', key='{}'", e.awsErrorDetails().errorMessage(), bucketName, key);
            throw new RuntimeException("AWS S3 service error", e);
        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw new RuntimeException("AWS SDK client error", e);
        } catch (Exception e) {
            log.error("Unexpected error: " + e.getMessage());
            throw new RuntimeException(e);
        }
    }
    
    /**
     * Uploads a string as a file to the given S3 bucket.
     *
     * @param bucket   S3 bucket name (must not be null/blank)
     * @param fileName S3 object key (must not be null/blank)
     * @param content  File content as string (must not be null)
     * @throws IllegalArgumentException for invalid parameters
     * @throws RuntimeException         for AWS errors
     */
    @Override
    public void putObject(String bucket, String fileName, String content) {
        if (bucket == null || bucket.isBlank()) {
            throw new IllegalArgumentException("Bucket name must not be null or empty");
        }
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("fileName must not be null or empty");
        }
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("content must not be null or empty");
        }
        
        try {
            log.info("Uploading object to S3: bucket='{}', key='{}'", bucket, fileName);
            
            PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucket)
                .key(fileName)
                .contentType("text/plain; charset=UTF-8")
                .build();
            
            PutObjectResponse response = s3Client.putObject(
                request,
                RequestBody.fromString(content, StandardCharsets.UTF_8)
            );
            
            log.info("Upload successful. ETag: {}", response.eTag());
            
        } catch (S3Exception e) {            
            log.error("AWS S3 service error '{}' during upload: bucket='{}', key='{}'", e.awsErrorDetails().errorMessage(), bucket, fileName);            
            throw new RuntimeException("Failed to upload file to S3", e);
        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw new RuntimeException("AWS SDK client error", e);
        } catch (Exception e) {
            log.error("Unexpected error while reading from S3", e);
            throw new RuntimeException("Unexpected error during S3 read", e);
        }        
    }
    
    /**
     * Reads the content of a file from an S3 bucket with the specified charset.
     *
     * @param bucket   S3 bucket name (must not be null/blank)
     * @param fileName S3 object key (must not be null/blank)
     * @param charset  Charset to decode the content.
     * @return The content of the file as a String.
     * @throws IllegalArgumentException for invalid inputs.
     * @throws RuntimeException  for AWS or SDK-related failures.
     */
    @Override
    public String getContent(String bucket, String fileName, Charset charset) {
        if (bucket == null || bucket.isBlank()) {
            throw new IllegalArgumentException("Bucket name must not be null or empty");
        }
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("fileName must not be null or empty");
        }
        Objects.requireNonNull(charset, "Charset must not be null.");
        
        try {
            log.info("Fetching file from S3: bucket='{}', key='{}'", bucket, fileName);
            
            GetObjectRequest request = GetObjectRequest.builder()
                .bucket(bucket)
                .key(fileName)
                .build();
            
            ResponseBytes<GetObjectResponse> responseBytes = s3Client.getObject(
                request,
                ResponseTransformer.toBytes()
            );
            
            String content = responseBytes.asString(charset);
            log.info("Successfully fetched {} bytes from S3", content.length());
            return content;
            
        } catch (NoSuchKeyException e) {
            log.error("File not found in S3: bucket='{}', key='{}'", bucket, fileName, e);
            throw new RuntimeException("S3 object not found: " + fileName, e);
        } catch (S3Exception e) {
            log.error("AWS S3 service error '{}' while fetching: bucket='{}', key='{}'", e.awsErrorDetails().errorMessage(), bucket, fileName);
            throw new RuntimeException("AWS S3 service error", e);
        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw new RuntimeException("AWS SDK client error", e);
        } catch (Exception e) {
            log.error("Unexpected error while reading from S3", e);
            throw new RuntimeException("Unexpected error during S3 read", e);
        }        
    }
    
    /**
     * Deletes a specific S3 object with the given bucket name and key.
     *
     * @param bucketName   S3 bucket name (must not be null/blank)
     * @param key S3 object key (must not be null/blank)
     * @throws IllegalArgumentException for invalid inputs.
     * @throws RuntimeException  for AWS or SDK-related failures.
     */
    @Override
    public void deleteObject(String bucketName, String key) {
        if (bucketName == null || bucketName.isBlank()) {
            throw new IllegalArgumentException("Bucket name must not be null or empty");
        }
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Key must not be null or empty");
        }

        try {
            DeleteObjectRequest deleteRequest = DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();

            DeleteObjectResponse response = s3Client.deleteObject(deleteRequest);

            log.info("Successfully deleted object. Request ID: " + response.responseMetadata().requestId()); 

        } catch (S3Exception e) {
            log.error("AWS S3 service error '{}' while deleting : bucket='{}', key='{}'", e.awsErrorDetails().errorMessage(), bucketName, key);
            throw new RuntimeException("AWS S3 service error", e);
        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw new RuntimeException("AWS SDK client error", e);
        } catch (Exception e) {
            log.error("Unexpected error: " + e.getMessage()); 
            throw new RuntimeException(e);
        }
    }
    

    
    @Override
    public List<StorageObject> listObjects(String bucketName, String prefix) {
        return null;
    }
    
    /**
     * Checks if an object exists in the specified S3 bucket.
     *
     * @param bucketName the S3 bucket name (must not be null/blank)
     * @param key        the object key (must not be null/blank)
     * @return true if the object exists, false otherwise
     * @throws IllegalArgumentException if input is invalid
     * @throws RuntimeException for unexpected AWS or SDK errors
     */
    @Override    
    public boolean objectExists(String bucketName, String key) {
        if (bucketName == null || bucketName.isBlank()) {
            throw new IllegalArgumentException("Bucket name must not be null or empty");
        }
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Key must not be null or empty");
        }
        try {
            HeadObjectRequest request = HeadObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build();
            
            s3Client.headObject(request);
            log.info("Object found in S3: bucket='{}', key='{}'", bucketName, key);
            return true;
            
        } catch (NoSuchKeyException e) {
            log.info("Object does not exist: bucket='{}', key='{}'", bucketName, key);
            return false;
        } catch (S3Exception e) {
            // AWS S3 returns 404 as a generic error without NoSuchKey for HeadObject sometimes
            if (e.statusCode() == 404) {
                log.info("S3 returned 404 Not Found: bucket='{}', key='{}'", bucketName, key);
                return false;
            }
            log.error("AWS S3 service error '{}' while checking for S3 object existence : bucket='{}', key='{}'", e.awsErrorDetails().errorMessage(), bucketName, key);
            throw new RuntimeException("S3 service error while checking object existence", e);
        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error while checking object existence", e);
            throw new RuntimeException("SDK client error while checking S3 object existence", e);
        } catch (Exception e) {
            log.error("Unexpected error while checking object existence", e);
            throw new RuntimeException("Unexpected error checking S3 object existence", e);
        }
    }
    
    /**
     * Copies a S3 object from a Source bucket and given source Key to a Destination bucket and given destination key.
     *
     * @param srcBucket the source S3 bucket name (must not be null/blank)
     * @param dstBucket the destination S3 bucket name (must not be null/blank)
     * @param srcFileName  the source object key (must not be null/blank)
     * @param dstFileName  the destination object key (must not be null/blank)
     * @return true if the copy succeeds
     * @throws IllegalArgumentException if input is invalid
     * @throws RuntimeException for unexpected AWS or SDK errors
     */
    @Override
    public boolean copyObject(String srcBucket, String srcFileName, String dstBucket, String dstFileName) {
        
        if (srcBucket == null || srcBucket.isBlank() ||
                srcFileName == null || srcFileName.isBlank() ||
                dstBucket == null || dstBucket.isBlank() ||
                dstFileName == null || dstFileName.isBlank()) {
            throw new IllegalArgumentException("Bucket names and file names must not be null or blank.");
        }

        try {
            CopyObjectRequest copyRequest = CopyObjectRequest.builder()
                    .sourceBucket(srcBucket)
                    .destinationBucket(dstBucket)
                    .destinationKey(dstFileName)
                    .build();

            CopyObjectResponse response = s3Client.copyObject(copyRequest);

            log.info("Copy succeeded. ETag: " + response.copyObjectResult().eTag()); // TODO
            return true;

        } catch (NoSuchKeyException e) {
            log.error("Source object not found: " + srcBucket); // TODO
            return false;

        } catch (S3Exception e) {
            if (e.statusCode() == 404 || e.statusCode() == 403) {
                log.error("Copy failed (access denied or not found): " + e.awsErrorDetails().errorMessage()); // TODO
                return false;
            }
            log.error("S3 error during copy: " + e.awsErrorDetails().errorMessage()); // TODO
            throw e;

        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw new RuntimeException("AWS SDK client error", e);
        } catch (Exception e) {
            log.error("Unexpected error during copy: " + e.getMessage()); // TODO
            throw new RuntimeException(e);
        }
    }
    
    /**
     * Generates a pre-signed URL using AWS <code>S3Presigner</code> for a given S3 bucket, 
     * given S3 key and for a specified Duration
     *
     * @param bucketName the S3 bucket name (must not be null/blank)
     * @param key  the object key (must not be null/blank)
     * @param expiration  the specified duration the URL will be valid (must not be null/blank)
     * @return the pre-signed URL
     * @throws IllegalArgumentException if input is invalid
     * @throws RuntimeException for unexpected AWS or SDK errors
     */
    @Override
    public String generatePresignedUrl(String bucketName, String key, Duration expiration) {
        if (bucketName == null || bucketName.isBlank()) {
            throw new IllegalArgumentException("Bucket name must not be null or blank.");
        }
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Key must not be null or blank.");
        }
        if (expiration == null || expiration.isNegative() || expiration.isZero()) {
            throw new IllegalArgumentException("Expiration must be a positive duration.");
        }

        try {
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();

            GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                    .getObjectRequest(getObjectRequest)
                    .signatureDuration(expiration)
                    .build();

            URL presignedUrl;
            try (S3Presigner presigner = S3Presigner.create()) {

                presignedUrl = presigner.presignGetObject(presignRequest).url();
            }
            
            log.info("Pre-signed URL generated: " + presignedUrl); 
            return presignedUrl.toString();

        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw new RuntimeException("AWS SDK client error", e);
        } catch (Exception e) {
            log.error("Unexpected error with message '{}' while generating pre-signed URL for bucket '{}' and key '{}' : ", e.getMessage(), bucketName, key); 
            throw new RuntimeException(e);
        }
    }
    
}