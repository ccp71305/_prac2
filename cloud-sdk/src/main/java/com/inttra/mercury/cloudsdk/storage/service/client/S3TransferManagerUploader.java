package com.inttra.mercury.cloudsdk.storage.service.client;

import com.inttra.mercury.cloudsdk.storage.service.AbstractStorageObject;
import com.inttra.mercury.cloudsdk.storage.service.StorageObjectTransferManager;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.transfer.s3.S3TransferManager;
import software.amazon.awssdk.transfer.s3.model.FileDownload;
import software.amazon.awssdk.transfer.s3.model.FileUpload;
import software.amazon.awssdk.transfer.s3.model.UploadFileRequest;

import java.io.File;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Slf4j
public class S3TransferManagerUploader extends AbstractStorageObject implements StorageObjectTransferManager {
    private final S3TransferManager transferManagerClient;
    private final ExecutorService executorService;
    private final long partSize;
    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024 * 1024; // 5GB
    private static final long DEFAULT_PART_SIZE = 5L * 1024 * 1024; // 5MB
    private static final long MAX_PART_SIZE = 25L * 1024 * 1024; // 25MB
    private static final String BUCKET_NAME_NULL_MESSAGE = "Bucket name cannot be null";
    private static final String KEY_NULL_MESSAGE = "Key cannot be null";
    private static final String DESTINATION_NULL_MESSAGE = "Destination file cannot be null";
    private static final String EMPTY_PARAMETERS_MESSAGE = "Bucket name and key cannot be empty";
    private static final String DIRECTORY_CREATION_ERROR_MESSAGE = "Failed to create parent directories for destination file";
    
    
    
    public S3TransferManagerUploader(S3TransferManager transferManager, ExecutorService executorService, Long partSize) {
        
        this.transferManagerClient = transferManager != null ? transferManager :
            S3TransferManager.create();
        
        
        this.executorService = executorService != null ? executorService :
            Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
        
        if (partSize != null) {
            if (partSize <= 0) {
                throw new IllegalArgumentException("Part size must be positive");
            }
            if (partSize > MAX_PART_SIZE) { // Add constant for maximum allowed part size
                throw new IllegalArgumentException("Part size exceeds maximum allowed value");
            }
            this.partSize = partSize;
        } else {
            this.partSize = DEFAULT_PART_SIZE;
        }
        
    }
    
    /**
     * Uploads a file to the specified bucket and key in the S3-compatible storage.
     * This method validates the input parameters and file attributes before performing the upload.
     * If any error occurs during the upload process, an appropriate exception is thrown.
     *
     * @param bucketName The name of the bucket where the file will be uploaded. Must not be null or empty.
     * @param key The key at which the file will be stored in the bucket. Must not be null or empty.
     * @param file The file to be uploaded. Must exist, be readable, and not exceed a maximum allowed size.
     * @return A {@code FileUpload} object representing the details of the completed or in-progress file upload.
     * @throws IllegalArgumentException If the input parameters or file attributes are invalid.
     * @throws S3UploadException If an error occurs during the upload process, that is specific to the S3 service.
     * @throws FileTransferException If a general failure occurs during the file upload process (e.g., thread interruption, timeout).
     */
    @Override
    public FileUpload uploadFile(String bucketName, String key, File file) {
        try {
            // Input validation
            validateInput(bucketName, key, file);
            validateFileAttributes(file);
            
            // Build and execute upload request
            return executeUpload(bucketName, key, file);
            
        } catch (S3Exception e) {
            log.error("S3 service error during file upload. Bucket: {}, Key: {}, Error: {}",
                bucketName, key, e.getMessage());
            throw new S3UploadException("Failed to upload file to S3", e);
        } catch (IllegalArgumentException e) {
            log.error("Invalid input parameters. Bucket: {}, Key: {}, Error: {}",
                bucketName, key, e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error during file upload. Bucket: {}, Key: {}, Error: {}",
                bucketName, key, e.getMessage());
            throw new FileTransferException("Failed to upload file", e);
        }
    }
    
    private void validateFileAttributes(File file) {
        if (!file.exists()) {
            throw new IllegalArgumentException("File does not exist: " + file.getAbsolutePath());
        }
        if (!file.isFile()) {
            throw new IllegalArgumentException("Path does not represent a file: " + file.getAbsolutePath());
        }
        if (!file.canRead()) {
            throw new IllegalArgumentException("File is not readable: " + file.getAbsolutePath());
        }
        if (file.length() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                String.format("File size %d exceeds maximum allowed size of %d bytes",
                    file.length(), MAX_FILE_SIZE)
            );
        }
    }
    
    private FileUpload executeUpload(String bucketName, String key, File file) {
        try {
            UploadFileRequest uploadRequest = UploadFileRequest.builder()
                .source(file)
                .putObjectRequest(req -> req
                    .bucket(bucketName)
                    .key(key)
                    .contentLength(file.length())
                    .build())
                .build();
            
            // Create a CompletableFuture to handle the async operation
            CompletableFuture<FileUpload> uploadFuture = new CompletableFuture<>();
            
            try {
                executorService.submit(() -> {
                    try {
                        // Check for interruption before starting
                        if (Thread.interrupted()) {
                            throw new InterruptedException("Thread interrupted before starting upload");
                        }
                        
                        FileUpload fileUpload = transferManagerClient.uploadFile(uploadRequest);
                        
                        // Add completion listener for logging
                        fileUpload.completionFuture().whenComplete((result, error) -> {
                            if (error != null) {
                                log.error("Failed to upload file {} to bucket {} with key {} (part size: {})",
                                    file.getName(), bucketName, key, partSize, error);
                            } else {
                                log.info("Successfully uploaded file {} to bucket {} with key {} (part size: {})",
                                    file.getName(), bucketName, key, partSize);
                            }
                        });
                        
                        uploadFuture.complete(fileUpload);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        uploadFuture.completeExceptionally(
                            new FileTransferException("Upload task was interrupted", e));
                    } catch (Exception e) {
                        uploadFuture.completeExceptionally(e);
                    }
                });
                
            } catch (RejectedExecutionException e) {
                throw new FileTransferException("Upload task rejected by executor service", e);
            }
            
            // Wait for the initial setup of the upload
            try {
                return uploadFuture.get(30, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                // Cancel the future if not completed
                uploadFuture.cancel(true);                
                Thread.currentThread().interrupt();
                throw new FileTransferException("Upload initialization was interrupted", e);
            } catch (ExecutionException e) {
                throw new FileTransferException("Failed to initialize upload", e.getCause());
            } catch (TimeoutException e) {
                uploadFuture.cancel(true);                
                throw new FileTransferException("Upload initialization timed out", e);
            }
            
        } catch (Exception e) {
            if (e instanceof FileTransferException) {
                throw e;
            }
            throw new FileTransferException("Failed to setup file upload", e);
        }
    }
    
    /**
     * Downloads a file from the specified bucket and key in the S3-compatible storage
     * to the provided destination file. This method validates the input parameters 
     * and ensures the parent directory of the destination file exists before initiating 
     * the download. If any errors occur during the download process, appropriate exceptions
     * are thrown.
     *
     * @param bucketName The name of the bucket where the file is located. Must not be null or empty.
     * @param key The key of the file to be downloaded from the bucket. Must not be null or empty.
     * @param destinationFile The file object representing the destination to which the file
     *                        will be downloaded. The parent directory must be writable or creatable.
     * @return A {@code FileDownload} object representing the details of the completed or in-progress download.
     * @throws IllegalArgumentException If the input parameters are null, empty, or invalid.
     * @throws IllegalStateException If the parent directory of the destination file cannot be created.
     * @throws FileTransferException If a failure occurs during the download process (e.g., timeout, interruption).
     * @throws S3Exception If an error specific to the S3 service occurs during the download process.
     */
    @Override
    public FileDownload downloadFile(String bucketName, String key, File destinationFile) {
        validateDownloadParameters(bucketName, key, destinationFile);
        ensureParentDirectoryExists(destinationFile);
        return executeDownload(bucketName, key, destinationFile);
    }
    
    private void validateDownloadParameters(String bucketName, String key, File destinationFile) {
        Objects.requireNonNull(bucketName, BUCKET_NAME_NULL_MESSAGE);
        Objects.requireNonNull(key, KEY_NULL_MESSAGE);
        Objects.requireNonNull(destinationFile, DESTINATION_NULL_MESSAGE);
        
        if (bucketName.isEmpty() || key.isEmpty()) {
            throw new IllegalArgumentException(EMPTY_PARAMETERS_MESSAGE);
        }
    }
    
    private void ensureParentDirectoryExists(File destinationFile) {
        File parentDir = destinationFile.getParentFile();
        if (parentDir != null && !parentDir.exists() && !parentDir.mkdirs()) {
            throw new IllegalStateException(DIRECTORY_CREATION_ERROR_MESSAGE);
        }
    }
    
    private FileDownload executeDownload(String bucketName, String key, File destinationFile) {
        try {
            CompletableFuture<FileDownload> downloadFuture = new CompletableFuture<>();
            
            executorService.submit(() -> {
                try {
                    // Check for interruption before starting the download
                    if (Thread.interrupted()) {
                        throw new InterruptedException("Thread interrupted before starting download");
                    }
                    
                    FileDownload fileDownload = transferManagerClient.downloadFile(b -> b
                        .getObjectRequest(req -> req
                            .bucket(bucketName)
                            .key(key))
                        .destination(destinationFile));
                    
                    // Add a completion listener for logging and monitoring
                    fileDownload.completionFuture().whenComplete((result, error) -> {
                        if (error != null) {
                            log.error("Failed to download file to {} from bucket {} with key {}",
                                destinationFile.getName(), bucketName, key, error);
                        } else {
                            log.info("Successfully downloaded file to {} from bucket {} with key {}",
                                destinationFile.getName(), bucketName, key);
                        }
                    });
                    
                    downloadFuture.complete(fileDownload);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); // Restore the interrupt flag
                    downloadFuture.completeExceptionally(
                        new FileTransferException("Download task was interrupted", e));
                } catch (Exception e) {
                    downloadFuture.completeExceptionally(e);
                }
            });
            
            
            // Wait for the initial setup of the download
            try {
                return downloadFuture.get(30, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                // Cancel the future if not completed
                downloadFuture.cancel(true);
                // Restore the interrupt flag
                Thread.currentThread().interrupt();
                throw new FileTransferException("Download initialization was interrupted", e);
            } catch (ExecutionException e) {
                throw new FileTransferException("Failed to initialize download", e.getCause());
            } catch (TimeoutException e) {
                // Cancel the future on timeout
                downloadFuture.cancel(true);
                throw new FileTransferException("Download initialization timed out", e);
            }
            
        } catch (RejectedExecutionException e) {
            throw new FileTransferException("Download task rejected by executor service", e);
        } catch (S3Exception e) {
            log.error("Failed to download file from S3: bucket={}, key={}", bucketName, key, e);
            throw new FileTransferException(
                String.format("Failed to download file from S3 bucket '%s' with key '%s'", bucketName, key),
                e
            );
        }        
    }
    
    public void close() {
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(60, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}

class S3UploadException extends RuntimeException {
    public S3UploadException(String message, Throwable cause) {
        super(message, cause);
    }
}

class FileTransferException extends RuntimeException {
    public FileTransferException(String message, Throwable cause) {
        super(message, cause);
    }
}
