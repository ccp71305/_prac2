package com.inttra.mercury.cloudsdk.storage.service.client;

import com.inttra.mercury.cloudsdk.storage.service.StorageClient;
import com.inttra.mercury.cloudsdk.storage.service.StorageObject;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * The client implementation encapsulates the AWS S3 SDK client and provides a simplified interface 
 * for storage operations.
 */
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
            System.out.println("Bucket already exists: " + bucketName); // TODO
            return;

        } catch (S3Exception e) {
            if (e.statusCode() != 404) {
                // Re-throw any error other than 404 (Not Found)
                throw e;
            }
        }

        try {
            CreateBucketRequest.Builder createBucketRequest = CreateBucketRequest.builder()
                    .bucket(bucketName);
            
            s3Client.createBucket(createBucketRequest.build());
            System.out.println("Bucket created: " + bucketName); // TODO

        } catch (BucketAlreadyOwnedByYouException e) {
            System.out.println("Bucket already owned by you: " + bucketName); // TODO
        } catch (BucketAlreadyExistsException e) {
            // This exception occurs if the bucket exists but is owned by someone else
            System.err.println("Bucket name is already taken by another AWS account."); // TODO
            throw e;
        } catch (S3Exception e) {
            System.err.println("S3 error while creating bucket: " + e.awsErrorDetails().errorMessage()); // TODO
            throw e;
        } catch (SdkException e) {
            System.err.println("AWS SDK error: " + e.getMessage()); // TODO
            throw e;
        } catch (Exception e) {
            System.err.println("Unexpected error: " + e.getMessage()); // TODO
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
            System.err.println("Bucket does not exist: " + bucketName); // TODO
            return;
        } catch (S3Exception e) {
            System.err.println("Error checking bucket existence: " + e.awsErrorDetails().errorMessage()); // TODO
            throw e;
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

            System.out.println("Bucket deleted successfully: " + bucketName); // TODO

        } catch (S3Exception e) {
            System.err.println("S3 error during bucket deletion: " + e.awsErrorDetails().errorMessage()); // TODO
            throw e;
        } catch (SdkException e) {
            System.err.println("AWS SDK error during bucket deletion: " + e.getMessage()); // TODO
            throw e;
        } catch (IllegalStateException e) {
            System.err.println(e.getMessage());
            throw e;
        } catch (Exception e) {
            System.err.println("Unexpected error: " + e.getMessage()); // TODO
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
            System.err.println("S3 error listing buckets: " + e.awsErrorDetails().errorMessage()); // TODO
            throw e;
        }catch (SdkException e) {
            System.err.println("AWS SDK error listing buckets: " + e.getMessage()); // TODO
            throw e;
        } catch (Exception e) {
            System.err.println("Unexpected error: " + e.getMessage()); // TODO 
            throw new RuntimeException(e);
        }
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

            System.out.println("Bucket exists. Request ID: " + response.responseMetadata().requestId()); // TODO
            return true;

        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                // Bucket does not exist
                return false;
            } else if (e.statusCode() == 403) {
                // Access denied – bucket may exist, but we don't have permission
                System.err.println("Access denied for bucket: " + bucketName); // TODO 
                return true; // Bucket exists but is not accessible
            } else {
                System.err.println("S3 error checking bucket: " + e.awsErrorDetails().errorMessage()); // TODO 
                throw e;
            }

        } catch (SdkException e) {
            System.err.println("AWS SDK error: " + e.getMessage()); // TODO
            throw e;
        } catch (Exception e) {
            System.err.println("Unexpected error: " + e.getMessage()); // TODO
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

            System.out.println("Object uploaded successfully. ETag: " + response.eTag()); // TODO

        } catch (S3Exception e) {
            System.err.println("S3 error: " + e.awsErrorDetails().errorMessage()); // TODO
            throw e;
        } catch (SdkException e) {
            System.err.println("AWS SDK error: " + e.getMessage()); // TODO
            throw e;
        } catch (Exception e) {
            System.err.println("Unexpected error: " + e.getMessage()); // TODO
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

            System.out.println("Object retrieved successfully. Size: " + objectContent.asByteArray().length + " bytes"); // TODO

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
            System.err.println("The specified key does not exist: " + key); // TODO
            throw e;
        } catch (S3Exception e) {
            System.err.println("S3 error: " + e.awsErrorDetails().errorMessage()); // TODO
            throw e;
        } catch (SdkException e) {
            System.err.println("AWS SDK error: " + e.getMessage()); // TODO
            throw e;
        } catch (Exception e) {
            System.err.println("Unexpected error: " + e.getMessage()); // TODO
            throw new RuntimeException(e);
        }
    }
    
    // Other method implementations...
    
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

            // TODO System.out.println("Object uploaded successfully: " + response.eTag());
        } catch (S3Exception e) {
            // TODO System.err.println("S3 error: " + e.awsErrorDetails().errorMessage());
            throw e;
        } catch (Exception e) {
            // TODO System.err.println("Unexpected error: " + e.getMessage());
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

            System.out.println("File uploaded successfully. ETag: " + response.eTag()); // TODO 
        } catch (S3Exception e) {
            System.err.println("S3 error: " + e.awsErrorDetails().errorMessage()); // TODO
            throw e;
        } catch (Exception e) {
            System.err.println("Unexpected error: " + e.getMessage()); // TODO
            throw new RuntimeException(e);
        }
    }
    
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

            System.out.println("Successfully deleted object. Request ID: " + response.responseMetadata().requestId()); // TODO

        } catch (S3Exception e) {
            System.err.println("S3 Error: " + e.awsErrorDetails().errorMessage()); // TODO 
            throw e;
        } catch (SdkException e) {
            System.err.println("AWS SDK Error: " + e.getMessage()); // TODO
            throw e;
        } catch (Exception e) {
            System.err.println("Unexpected error: " + e.getMessage()); // TODO
            throw new RuntimeException(e);
        }
        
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

            System.out.println("Copy succeeded. ETag: " + response.copyObjectResult().eTag()); // TODO
            return true;

        } catch (NoSuchKeyException e) {
            System.err.println("Source object not found: " + srcBucket); // TODO
            return false;

        } catch (S3Exception e) {
            if (e.statusCode() == 404 || e.statusCode() == 403) {
                System.err.println("Copy failed (access denied or not found): " + e.awsErrorDetails().errorMessage()); // TODO
                return false;
            }
            System.err.println("S3 error during copy: " + e.awsErrorDetails().errorMessage()); // TODO
            throw e;

        } catch (SdkException e) {
            System.err.println("AWS SDK error during copy: " + e.getMessage()); // TODO
            throw e;

        } catch (Exception e) {
            System.err.println("Unexpected error during copy: " + e.getMessage()); // TODO
            throw new RuntimeException(e);
        }
    }
    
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
            
            System.out.println("Presigned URL generated: " + presignedUrl); // TODO
            return presignedUrl.toString();

        } catch (SdkException e) {
            System.err.println("AWS SDK error while generating presigned URL: " + e.getMessage()); // TODO
            throw e;
        } catch (Exception e) {
            System.err.println("Unexpected error while generating presigned URL: " + e.getMessage()); // TODO
            throw new RuntimeException(e);
        }
    }
    
}