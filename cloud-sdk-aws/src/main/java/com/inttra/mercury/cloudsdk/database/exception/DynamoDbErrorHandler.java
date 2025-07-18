package com.inttra.mercury.cloudsdk.database.exception;

import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.awscore.exception.AwsServiceException;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.dynamodb.model.BackupInUseException;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.ContinuousBackupsUnavailableException;
import software.amazon.awssdk.services.dynamodb.model.GlobalTableAlreadyExistsException;
import software.amazon.awssdk.services.dynamodb.model.GlobalTableNotFoundException;
import software.amazon.awssdk.services.dynamodb.model.InternalServerErrorException;
import software.amazon.awssdk.services.dynamodb.model.ItemCollectionSizeLimitExceededException;
import software.amazon.awssdk.services.dynamodb.model.ProvisionedThroughputExceededException;
import software.amazon.awssdk.services.dynamodb.model.RequestLimitExceededException;
import software.amazon.awssdk.services.dynamodb.model.ResourceInUseException;
import software.amazon.awssdk.services.dynamodb.model.ResourceNotFoundException;
import software.amazon.awssdk.services.dynamodb.model.TableAlreadyExistsException;
import software.amazon.awssdk.services.dynamodb.model.TableNotFoundException;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.TransactionConflictException;

@Slf4j
public class DynamoDbErrorHandler {
    
    /**
     * Handles DynamoDB errors with consistent logging and optional retry logic.
     *
     * @param error The original error
     * @param operation The operation being performed
     * @param resource The resource being operated on
     * @throws RuntimeException The original AWS exception
     */
    public static void handleError(Throwable error, String operation, String resource) {
        if (error == null) {
            throw new IllegalArgumentException("Error cannot be null");
        }
        
        // Log with the appropriate level based on an error type
        if (isRetryableError(error)) {
            log.warn("Retryable error occurred during {} on {} (will be automatically retried by AWS SDK): {}",
                operation, resource, error.getMessage());
        } else if (isClientError(error)) {
            log.error("Client error during {} on {}: {}", operation, resource, error.getMessage());
        } else if (isServerError(error)) {
            log.error("Server error during {} on {}: {}", operation, resource, error.getMessage());
        }
        
        // Throw the original exception
        throw (error instanceof RuntimeException) ? (RuntimeException) error : new RuntimeException(error);
    }
    
    /**
     * Determines if an error is retryable.
     */
    public static boolean isRetryableError(Throwable error) {
        return error instanceof ProvisionedThroughputExceededException ||
            error instanceof RequestLimitExceededException ||
            error instanceof InternalServerErrorException ||
            error instanceof TransactionConflictException;
    }
    
    /**
     * Determines if the error is a client-side error.
     */
    private static boolean isClientError(Throwable error) {
        return error instanceof ResourceNotFoundException ||
            error instanceof ResourceInUseException ||
            error instanceof ConditionalCheckFailedException ||
            error instanceof ItemCollectionSizeLimitExceededException ||
            error instanceof TransactionCanceledException ||
            error instanceof BackupInUseException ||
            error instanceof ContinuousBackupsUnavailableException ||
            error instanceof GlobalTableAlreadyExistsException ||
            error instanceof GlobalTableNotFoundException ||
            error instanceof TableAlreadyExistsException ||
            error instanceof TableNotFoundException ||
            error instanceof SdkClientException;  // General AWS SDK client exceptions
    }
    
    /**
     * Determines if the error is a server-side error.
     */
    private static boolean isServerError(Throwable error) {
        return error instanceof AwsServiceException;
    }
}


