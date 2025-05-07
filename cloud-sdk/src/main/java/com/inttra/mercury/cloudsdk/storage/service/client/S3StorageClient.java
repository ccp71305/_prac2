package com.inttra.mercury.cloudsdk.storage.service.client;

import com.inttra.mercury.cloudsdk.storage.exception.S3OperationException;
import com.inttra.mercury.cloudsdk.storage.service.AbstractStorageObject;
import com.inttra.mercury.cloudsdk.storage.service.StorageClient;
import com.inttra.mercury.cloudsdk.storage.service.StorageObject;
import software.amazon.awssdk.awscore.exception.AwsErrorDetails;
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
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

/**
 * The client implementation encapsulates the AWS S3 SDK client and provides a simplified interface 
 * for storage operations.
 */
@Slf4j
public class S3StorageClient extends AbstractStorageObject implements StorageClient {
    
    private static final String SERVICE_NAME = "cloud-sdk-s3";
    private final S3Client s3Client;
    // max number of objects returned by S3 API
    private static final int MAX_KEYS_PER_REQUEST = 1000;
    
    public S3StorageClient(S3Client s3Client) {
        super();
        this.s3Client = s3Client;
    }
    
    /**
     * Creates an Amazon S3 bucket with the specified name if it does not already exist.
     * This method checks if the bucket exists before attempting to create it.
     * If the bucket already exists under the same ownership, it does not create a new bucket.
     * Handles various exceptions related to S3 operations and the AWS SDK.
     *
     * @param bucketName the name of the bucket to create. Must not be null or empty.
     * @throws IllegalArgumentException if the bucket name is null or empty.
     * @throws BucketAlreadyExistsException if the bucket name is already taken by another AWS account.
     * @throws BucketAlreadyOwnedByYouException if the caller already owns the bucket.
     * @throws S3Exception if there is an error reported by the S3 service.
     * @throws SdkClientException if there is an error with the AWS SDK.
     * @throws RuntimeException if an unexpected error occurs during the operation.
     */
    @Override
    public void createBucket(String bucketName) {
        validateBucketName(bucketName);
        
        if (isBucketExisting(bucketName)) {
            log.info("Bucket already exists: {}", bucketName);
            return;
        }
        
        attemptBucketCreation(bucketName);
    }
    
    private boolean isBucketExisting(String bucketName) {
        try {
            HeadBucketRequest headRequest = HeadBucketRequest.builder()
                .bucket(bucketName)
                .build();
            s3Client.headBucket(headRequest);
            return true;
        } catch (NoSuchBucketException e) {
            handleBucketNotFoundError(bucketName, e);
            return false;
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                return false;
            }
            String errorMessage = getAwsErrorDetails(e);
            log.error("S3 error checking bucket existence: {}", errorMessage);
            throw handleS3Exception(errorMessage, e);
        } catch (SdkClientException e) {
            throw handleSdkException(e);
        } catch (Exception e) {
            throw handleUnexpectedException(e);
        }
    }
    
    private void attemptBucketCreation(String bucketName) {
        try {
            CreateBucketRequest createBucketRequest = CreateBucketRequest.builder()
                .bucket(bucketName)
                .build();
            
            s3Client.createBucket(createBucketRequest);
            log.info("Successfully created bucket: {}", bucketName);
        } catch (BucketAlreadyOwnedByYouException e) {
            log.error("Bucket already owned by you: {}", bucketName);
        } catch (BucketAlreadyExistsException e) {
            log.error("Bucket name '{}' is already taken by another AWS account.", bucketName);
            throw e;
        } catch (S3Exception e) {
            String errorMessage = getAwsErrorDetails(e);
            log.error("S3 error creating bucket: {}", errorMessage);
            throw handleS3Exception(errorMessage, e);            
        } catch (SdkClientException e) {
            throw handleSdkException(e);
        } catch (Exception e) {
            throw handleUnexpectedException(e);
        }
    }
    
    /**
     * Deletes an Amazon S3 bucket if it exists and is empty. 
     * This method first checks if the specified bucket exists, then ensures it is empty 
     * before attempting to delete it. If the bucket does not exist, no action is performed.
     * If the bucket is not empty, an IllegalStateException is thrown.
     *
     * @param bucketName The name of the S3 bucket to delete. Must not be null or empty.
     * @throws IllegalArgumentException If the bucket name is null or empty.
     * @throws IllegalStateException If the bucket is not empty.
     * @throws RuntimeException If an error occurs while interacting with the AWS S3 service
     *         or any unexpected exception is encountered.
     */
    @Override
    public void deleteBucket(String bucketName) {
        validateBucketName(bucketName);
        if (!isBucketExisting(bucketName)) {
            return;
        }
        ensureBucketEmpty(bucketName);
        performBucketDeletion(bucketName);
    }
    
    private void ensureBucketEmpty(String bucketName) {
        try {
            ListObjectsV2Response listResponse = s3Client.listObjectsV2(
                ListObjectsV2Request.builder()
                    .bucket(bucketName)
                    .maxKeys(1)
                    .build()
            );
            if (!listResponse.contents().isEmpty()) {
                throw new IllegalStateException("Bucket is not empty: " + bucketName);
            }
        } catch (S3Exception e) {
            String errorMessage = getAwsErrorDetails(e);
            log.error("S3 error checking bucket emptiness: {}", errorMessage);
            throw handleS3Exception(errorMessage, e);
        } catch (SdkClientException e) {
            throw handleSdkException(e);
        } catch (Exception e) {
            throw handleUnexpectedException(e);
        }
    }
    
    private void performBucketDeletion(String bucketName) {
        try {
            DeleteBucketRequest deleteBucketRequest = DeleteBucketRequest.builder()
                .bucket(bucketName)
                .build();
            s3Client.deleteBucket(deleteBucketRequest);
            log.info("Bucket '{}' deleted successfully", bucketName);
        } catch (S3Exception e) {
            String errorMessage = getAwsErrorDetails(e);
            log.error("S3 error performing bucket deletion: {}", errorMessage);
            throw handleS3Exception(errorMessage, e);
        } catch (SdkClientException e) {
            throw handleSdkException(e);
        } catch (Exception e) {
            throw handleUnexpectedException(e);
        }
    }    
    
    /**
     * Provides a List of all existing bucket names 
     * @return List<String> of existing bucket names
     * @throws RuntimeException for unexpected AWS or SDK errors
     */
    @Override
    public List<String> listBuckets() {
        try {
            ListBucketsResponse response = s3Client.listBuckets();
            return response.buckets().stream()
                    .map(Bucket::name)
                    .collect(Collectors.toList());
        }catch(S3Exception e){
            String errorMessage = getAwsErrorDetails(e);
            log.error("S3 error listing buckets: {}", errorMessage);
            throw handleS3Exception(errorMessage, e);            
        }catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw handleSdkException(e);            
        } catch (Exception e) {            
            throw handleUnexpectedException(e);
        }
    }
    
    private static String getAwsErrorDetails(S3Exception e) {
        return Optional.ofNullable(e.awsErrorDetails())
            .map(AwsErrorDetails::errorMessage)
            .orElse(e.getMessage());
    }
    
    /**
     * Retrieves a list of objects stored in a specified S3 bucket.
     * The method handles pagination internally and processes the entire 
     * contents of the bucket, even if the number of objects exceeds 1000.
     *
     * If the bucket does not exist or an error occurs during retrieval,
     * appropriate exceptions are handled, and logging is performed.
     *
     * @param bucketName The name of the S3 bucket from which objects should be listed.
     *                   It must be a valid and non-empty string.
     *
     * @return A list of {@code StorageObject} instances representing the objects
     *         stored in the specified S3 bucket. 
     *         An empty list is returned if:         
     *         - The bucket is empty.
     *         - The bucket does not exist. 
     */
    @Override
    public List<StorageObject> listObjects(String bucketName) {
        validateBucketName(bucketName);
        
        List<StorageObject> allObjects = new ArrayList<>();
        String continuationToken = null; // for pagination, if number of objects > 1000
        
        try {
            do {
                ListObjectsV2Response response = fetchObjectsList(bucketName, continuationToken);
                processS3Objects(bucketName, response.contents(), allObjects);
                continuationToken = response.isTruncated() ? response.nextContinuationToken() : null;
            } while (continuationToken != null);
            
            log.info("Number of StorageObjects retrieved = {}", allObjects.size());
            return allObjects;
            
        } catch (NoSuchBucketException e) {
            handleBucketNotFoundError(bucketName, e);
            return Collections.emptyList();            
        } catch (S3Exception e) {
            String errorMessage = getAwsErrorDetails(e);
            log.error("S3 error occurred while listing objects {}", errorMessage);
            throw handleS3Exception(errorMessage, e);
        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw handleSdkException(e);
        } catch (Exception e) {
            throw handleUnexpectedException(e);
        }
    }
    
    private ListObjectsV2Response fetchObjectsList(String bucketName, String continuationToken) {
        ListObjectsV2Request.Builder requestBuilder = ListObjectsV2Request.builder()
            .bucket(bucketName)
            .maxKeys(MAX_KEYS_PER_REQUEST);
        
        if (continuationToken != null) {
            requestBuilder.continuationToken(continuationToken);
        }
        
        return s3Client.listObjectsV2(requestBuilder.build());
    }
    
    private void processS3Objects(String bucketName, List<S3Object> s3Objects, List<StorageObject> allObjects) {
        for (S3Object obj : s3Objects) {
            StorageObject storageObject = retrieveStorageObject(bucketName, obj);
            allObjects.add(storageObject);
        }
    }
    
    private StorageObject retrieveStorageObject(String bucketName, S3Object s3Object) {
        GetObjectRequest request = GetObjectRequest.builder()
            .bucket(bucketName)
            .key(s3Object.key())
            .build();
        
        ResponseBytes<GetObjectResponse> objectBytes = s3Client.getObjectAsBytes(request);
        return new S3StorageObject(s3Object, objectBytes);
    }
    
    /**
     * Checks whether a specified bucket exists in the S3 storage.
     *
     * @param bucketName the name of the bucket to check for existence
     * @return {@code true} if the bucket exists; {@code false} if the bucket does not exist 
     * or if it exists but is inaccessible due to lack of permissions
     */
    @Override
    public boolean bucketExists(String bucketName) {        
        validateBucketName(bucketName);
        try {
            HeadBucketRequest headBucketRequest = HeadBucketRequest.builder()
                    .bucket(bucketName)
                    .build();

            HeadBucketResponse response = s3Client.headBucket(headBucketRequest);
            log.info("Bucket exists. Request ID: {}", response.responseMetadata() != null ? response.responseMetadata().requestId() :"");            
            return true;

        } catch(NoSuchBucketException e) {
            handleBucketNotFoundError(bucketName, e);
            return false;
        } catch(S3Exception e) {
            if (e.statusCode() == 404) {
                // Bucket does not exist
                return false;
            } else if (e.statusCode() == 403) {
                // Access denied – bucket may exist, but we don't have permission
                log.error("Access denied for bucket: {}", bucketName);  
                return true; // Bucket exists but is not accessible
            } else {
                String errorMessage = getAwsErrorDetails(e);
                log.error("S3 error checking bucket: {}", errorMessage);
                throw handleS3Exception(errorMessage, e);
            }
        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw handleSdkException(e);
        } catch (Exception e) {            
            throw handleUnexpectedException(e);
        }
    }
    
    /**
     * Uploads an object to the specified Amazon S3 bucket. The method validates the input parameters, 
     * then attempts to upload the given content to the specified bucket using the provided key.
     * It logs the success or handles exceptions if an error occurs during the upload process.
     *
     * @param bucketName The name of the S3 bucket where the object will be uploaded. 
     *                   Must not be null or empty.
     * @param key        The key under which the object is to be stored in the S3 bucket. 
     *                   Must not be null or empty.
     * @param content    The content of the object to be uploaded, provided as a byte array. 
     *                   Must not be null or empty.
     */
    @Override
    public void putObject(String bucketName, String key, byte[] content) {
        validateInput(bucketName, key, content);
        try {
            PutObjectResponse response = uploadToS3(bucketName, key, content);
            log.info("Object uploaded successfully to S3. bucket={}, key={}, etag={}",
                bucketName, key, response.eTag());
        } catch (S3Exception e) {
            String errorMessage = getAwsErrorDetails(e);
            log.error("S3 error occurred while uploading object to S3: {}", errorMessage);
            throw handleS3Exception(errorMessage, e);
        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw handleSdkException(e);
        } catch (Exception e) {
            throw handleUnexpectedException(e);
        }
    }
    
    private PutObjectResponse uploadToS3(String bucketName, String key, byte[] content) {
        PutObjectRequest request = PutObjectRequest.builder()
            .bucket(bucketName)
            .key(key)
            .build();
        return s3Client.putObject(request, RequestBody.fromBytes(content));
    }
    
    /**
     * Retrieves an object from the specified S3 bucket using the provided bucket name and key.
     *
     * @param bucketName The name of the S3 bucket from which the object is to be retrieved.
     *                   This parameter must not be null or empty.
     * @param key The key of the object to be retrieved from the S3 bucket.
     *            This parameter must not be null or empty.
     * @return A {@link StorageObject} that contains the metadata and content of the retrieved S3 object.
     * 
     * @throws IllegalStateException    If the bucket name is invalid.
     * @throws IllegalArgumentException If any of the input parameters are invalid.
     * @throws S3OperationException     If an error occurs while interacting with AWS S3.
     * @throws S3OperationException     If the AWS SDK encounters a client-side error such as network issues.
     * @throws S3OperationException     For any unexpected errors during the operation.
     */
    @Override
    public StorageObject getObject(String bucketName, String key) {
        validateBucketName(bucketName);
        validateKey(key);
        
        try {
            ResponseBytes<GetObjectResponse> objectContent = s3Client.getObjectAsBytes(
                    GetObjectRequest.builder()
                            .bucket(bucketName)
                            .key(key)
                            .build());
            
            log.info("Object retrieved successfully from bucket='{}', key='{}', size={} bytes",
                bucketName, key, objectContent.asByteArray().length);
            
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
            throw handleNoSuchKeyException(bucketName, key, e);
        } catch (S3Exception e) {
            String errorMessage = getAwsErrorDetails(e);
            log.error("S3 error occurred while retrieving object from S3: {}", errorMessage);
            throw handleS3Exception(errorMessage, e);            
        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw handleSdkException(e);
        } catch (Exception e) {             
            throw handleUnexpectedException(e);
        }
    }
    
    /**
     * Uploads an object to an S3 bucket using the specified bucket name, key, content, and content length.
     *
     * @param bucketName     The name of the S3 bucket to upload the object to. Must not be null or empty.
     * @param key            The key (path) under which the object is stored in the S3 bucket. Must not be null or empty.
     * @param content        The InputStream containing the object's data. Must not be null.
     * @param contentLength  The length of the content in bytes. Must be a non-negative value.
     *
     * @throws IllegalArgumentException If any of the input parameters are invalid.
     * @throws S3OperationException     If an error occurs while interacting with AWS S3.
     * @throws S3OperationException     If the AWS SDK encounters a client-side error such as network issues.
     * @throws S3OperationException     For any unexpected errors during the operation.
     */
    @Override
    public void putObject(String bucketName, String key, InputStream content, long contentLength) {
        validateInput(bucketName, key, content, contentLength);
        
        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();

            PutObjectResponse response = s3Client.putObject(
                    putObjectRequest,
                    RequestBody.fromInputStream(content, contentLength)
            );
            
            log.info("Object uploaded successfully with eTag: {}", response != null ? response.eTag() : "null");
            
        } catch (S3Exception e) {
            String errorMessage = getAwsErrorDetails(e);
            log.error("S3 error occurred when uploading object to S3: {}", errorMessage);
            throw handleS3Exception(errorMessage, e);            
        }catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw handleSdkException(e);
        } catch (Exception e) {            
            throw handleUnexpectedException(e);
        }
    }
    
    /**
     * Uploads a File to the given S3 bucket and key.
     *
     * @param bucketName   S3 bucket name (must not be null/blank)
     * @param key S3 object key (must not be null/blank)
     * @param file  File content (must be valid and exists)
     * @throws IllegalArgumentException for invalid parameters
     * @throws RuntimeException         for AWS errors
     */
    @Override
    public void putObject(String bucketName, String key, File file) {
        validateInput(bucketName, key, file);
        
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

