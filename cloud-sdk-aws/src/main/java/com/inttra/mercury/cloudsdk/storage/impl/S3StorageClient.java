package com.inttra.mercury.cloudsdk.storage.impl;

import com.inttra.mercury.cloudsdk.storage.api.StorageClient;
import com.inttra.mercury.cloudsdk.storage.api.StorageObject;
import com.inttra.mercury.cloudsdk.storage.exception.S3OperationException;
import com.inttra.mercury.cloudsdk.storage.util.StorageConfigConstants;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.auth.credentials.AwsCredentials;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.awscore.exception.AwsErrorDetails;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Bucket;
import software.amazon.awssdk.services.s3.model.BucketAlreadyExistsException;
import software.amazon.awssdk.services.s3.model.BucketAlreadyOwnedByYouException;
import software.amazon.awssdk.services.s3.model.CopyObjectRequest;
import software.amazon.awssdk.services.s3.model.CopyObjectResponse;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.DeleteBucketRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectResponse;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.ListBucketsResponse;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.S3Object;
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
import java.util.Optional;
import java.util.stream.Collectors;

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
    private final S3Presigner s3Presigner;
    
    /**
     * Constructs an S3StorageClient using the provided S3Client and a default
     * S3Presigner.
     *
     * @param s3Client the S3 client to use
     */
    public S3StorageClient(final S3Client s3Client) {
        this(s3Client, createPresigner());
    }

    /**
     * Constructs an S3StorageClient using the provided S3Client and S3Presigner.
     * This constructor is primarily intended for testing.
     *
     * @param s3Client    the S3 client to use
     * @param s3Presigner the S3 presigner to use
     */
    public S3StorageClient(final S3Client s3Client, final S3Presigner s3Presigner) {
        super();
        if (s3Client == null) {
            throw new IllegalArgumentException("s3Client must not be null");
        }
        if (s3Presigner == null) {
            throw new IllegalArgumentException("s3Presigner must not be null");
        }
        this.s3Client = s3Client;
        this.s3Presigner = s3Presigner;
    }
    
    protected static S3Presigner createPresigner() {
        final DefaultCredentialsProvider credentialsProvider = DefaultCredentialsProvider.create();
        try {
            final AwsCredentials creds = credentialsProvider.resolveCredentials();
            log.info("Resolved AWS credentials using provider: {}", credentialsProvider);
            log.info("Using Access Key ID: {}", creds.accessKeyId());
        } catch (SdkClientException e) {
            log.warn("Could not resolve AWS credentials from DefaultCredentialsProvider", e);
        } catch (Exception e) {
            log.warn("Unexpected error during AWS credential resolution", e);
        }
        return S3Presigner.builder()
                .region(StorageConfigConstants.DEFAULT_REGION)
                .credentialsProvider(credentialsProvider)
                .build();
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
    public List<StorageObject> listObjects(String bucketName, String keyPrefix) {
        validateBucketName(bucketName);
        
        List<StorageObject> allObjects = new ArrayList<>();
        String continuationToken = null; // for pagination, if number of objects > 1000
        
        try {
            do {
                ListObjectsV2Response response = fetchObjectsList(bucketName, keyPrefix, continuationToken);
                processS3Objects(bucketName, response.contents(), allObjects);
                continuationToken = response.isTruncated() ? response.nextContinuationToken() : null;
            } while (continuationToken != null);
            
            
            log.info("Number of StorageObjects retrieved{}: {}",
                (keyPrefix != null ? " with prefix '" + keyPrefix + "'" : ""), allObjects.size());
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
    
    private ListObjectsV2Response fetchObjectsList(String bucketName, String keyPrefix, String continuationToken) {
        ListObjectsV2Request.Builder requestBuilder = ListObjectsV2Request.builder()
            .bucket(bucketName)
            .maxKeys(MAX_KEYS_PER_REQUEST);
        
        
        if (keyPrefix != null && !keyPrefix.isEmpty()) {
            requestBuilder.prefix(keyPrefix);
        }
        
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
        try {
            validateInput(bucketName, key, content, contentLength);
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();

            PutObjectResponse response = s3Client.putObject(
                    putObjectRequest,
                    RequestBody.fromInputStream(content, contentLength)
            );
            
            log.info("Object uploaded successfully with eTag: {}", response != null ? response.eTag() : "");
            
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
            PutObjectResponse response = uploadFileToS3(bucketName, key, file);
            log.info("File uploaded successfully to bucket='{}', key='{}', ETag='{}'",
                bucketName, key, response !=null ? response.eTag() : "");
            
        } catch (S3Exception e) {
            String errorMessage = getAwsErrorDetails(e);
            log.error("S3 error occurred while uploading file to S3: {}", errorMessage);
            throw handleS3Exception(errorMessage, e);
        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            throw handleSdkException(e);
        } catch (Exception e) {
            throw handleUnexpectedException(e);
        }
    }
    
    private PutObjectResponse uploadFileToS3(String bucketName, String key, File file) {
        PutObjectRequest request = PutObjectRequest.builder()
            .bucket(bucketName)
            .key(key)
            .build();
        RequestBody fileBody = RequestBody.fromFile(file);
        
        return s3Client.putObject(request, fileBody);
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
        validateContentParameters(bucket, fileName, charset);
        return fetchContentFromS3(bucket, fileName, charset);
    }
    
    private String fetchContentFromS3(String bucket, String fileName, Charset charset) {
        try {
            log.info("Fetching file from S3: bucket='{}', key='{}'", bucket, fileName);
            
            ResponseBytes<GetObjectResponse> responseBytes = retrieveObjectFromS3(bucket, fileName);
            String content = responseBytes.asString(charset);
            
            log.info("Successfully fetched {} bytes from S3", content.length());
            return content;
            
        } catch (NoSuchKeyException e) {
            throw handleNoSuchKeyException(bucket, fileName, e);
        } catch (S3Exception e) {
            String errorMessage = getAwsErrorDetails(e);
            log.error("AWS S3 service error '{}' while fetching: bucket='{}', key='{}'", errorMessage, bucket, fileName);
            throw handleS3Exception(errorMessage, e);
        } catch (SdkClientException e) {
            throw handleSdkException(e);
        } catch (Exception e) {
            throw handleUnexpectedException(e);
        }
    }
    
    private ResponseBytes<GetObjectResponse> retrieveObjectFromS3(String bucket, String fileName) {
        GetObjectRequest request = GetObjectRequest.builder()
            .bucket(bucket)
            .key(fileName)
            .build();
        
        return s3Client.getObject(request, ResponseTransformer.toBytes());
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
        validateBucketName(bucketName);
        validateKey(key);

        try {
            DeleteObjectResponse response = performDelete(bucketName, key);
            if (response != null && response.responseMetadata() != null) {
                log.info("Successfully deleted object. Request ID: {}",
                    response.responseMetadata().requestId());
            } else {
                log.info("Successfully deleted object. No response metadata available.");
            }
            
            
        } catch (S3Exception e) {
            String errorMessage = getAwsErrorDetails(e);
            log.error("AWS S3 service error '{}' while deleting: bucket='{}', key='{}'", errorMessage, bucketName, key);
            throw handleS3Exception(errorMessage, e);
        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            throw handleSdkException(e);            
        } catch (Exception e) {
            throw handleUnexpectedException(e);            
        }
    }
    
    private DeleteObjectResponse performDelete(String bucketName, String key) {
        DeleteObjectRequest deleteRequest = DeleteObjectRequest.builder()
            .bucket(bucketName)
            .key(key)
            .build();
        return s3Client.deleteObject(deleteRequest);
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
        validateBucketName(bucketName);
        validateKey(key);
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
            String errorMessage = getAwsErrorDetails(e);
            log.error("S3 error checking object existence: {}", errorMessage);
            throw handleS3Exception(errorMessage, e);
        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            throw handleSdkException(e);
        } catch (Exception e) {
            throw handleUnexpectedException(e);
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
        
        validateInputs(srcBucket,srcFileName,dstBucket,dstFileName);
        
        try {
            CopyObjectResponse response = s3Client.copyObject(createCopyRequest(srcBucket, srcFileName, dstBucket, dstFileName));
            log.info("Copy succeeded from {}/{} to {}/{}. ETag: {}",
                srcBucket, srcFileName, dstBucket, dstFileName, response.copyObjectResult().eTag());
            return true;
            
        } catch (NoSuchKeyException e) {
            log.info("Source object not found in bucket: {}/{}", srcBucket, srcFileName);
            return false;

        } catch (S3Exception e) {
            // Handle invalid bucket names (400), access denied (403), and not found (404) cases
            if (e.statusCode() == 400 || e.statusCode() == 404 || e.statusCode() == 403) {
                log.error("Copy failed ({}): {})",
                    e.statusCode() == 400 ? "invalid bucket" :
                        e.statusCode() == 403 ? "access denied" : "not found",
                    e.awsErrorDetails() != null ? e.awsErrorDetails().errorMessage() : e.getMessage());                
                return false;
            }
            String errorMessage = getAwsErrorDetails(e);
            log.error("S3 error occurred while copying object from S3: {}", errorMessage);
            throw handleS3Exception(errorMessage, e);
        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            throw handleSdkException(e);            
        } catch (Exception e) {
            throw handleUnexpectedException(e);            
        }
    }
    
    private CopyObjectRequest createCopyRequest(String srcBucket, String srcFileName,
                                                String dstBucket, String dstFileName) {
        return CopyObjectRequest.builder()
            .sourceBucket(srcBucket)
            .sourceKey(srcFileName)
            .destinationBucket(dstBucket)
            .destinationKey(dstFileName)
            .build();
    }
    
    
    /**
     * Generates a pre-signed URL for accessing an object in the specified S3 bucket.
     * The pre-signed URL allows temporary access to the object without requiring authentication.
     *
     * @param bucketName the name of the S3 bucket containing the object
     *                   (must not be null or empty)
     * @param key the key of the object for which the pre-signed URL is being generated
     *            (must not be null or empty)
     * @param expiration the duration until the pre-signed URL expires
     *                   (must not be null)
     * @param fileName the name of the file to be included in the `Content-Disposition` header
     *                 (can be null or empty)
     * @return a string representation of the pre-signed URL
     * @throws IllegalArgumentException if any of the parameters are invalid
     * @throws SdkClientException if there is an AWS SDK client error
     * @throws RuntimeException for unexpected errors during the process
     */
    @Override
    public String generatePresignedUrl(String bucketName, String key, Duration expiration, String fileName) {
        validatePresignedUrlParameters(bucketName, key, expiration);
        
        try {
            URL presignedUrl = createPresignedUrl(bucketName, key, expiration, fileName);
            log.info("Pre-signed URL generated: {}", presignedUrl);
            return presignedUrl.toString();
            
        } catch (SdkClientException e) {
            // This happens *after* retries are exhausted or on non-retryable errors
            log.error("AWS SDK client error", e);
            throw handleSdkException(e);
        } catch (Exception e) {
            throw handleUnexpectedException(e);
        }
    }
    
    private URL createPresignedUrl(String bucketName, String key, Duration expiration, String fileName) {
        GetObjectRequest.Builder getObjectRequestBuilder = GetObjectRequest.builder()
            .bucket(bucketName)
            .key(key);
        
        if (fileName != null && !fileName.isEmpty()) {
            getObjectRequestBuilder.responseContentDisposition("attachment; filename=\"" + fileName + "\"");
        }
        
        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
            .getObjectRequest(getObjectRequestBuilder.build())
            .signatureDuration(expiration)
            .build();
        
        return s3Presigner.presignGetObject(presignRequest).url();
    }
} // EOF

