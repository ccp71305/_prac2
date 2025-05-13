package com.inttra.mercury.cloudsdk.storage.impl.config;

import com.inttra.mercury.cloudsdk.storage.api.config.CredentialsProvider;
import lombok.Getter;
import software.amazon.awssdk.auth.credentials.AwsCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.AwsSessionCredentials;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * AWS implementation of CredentialsProvider
 */
@Getter
public class AwsCredentialsProviderWrapper implements CredentialsProvider {
    private final AwsCredentialsProvider credentialProviderDelegate;
    
    public AwsCredentialsProviderWrapper(AwsCredentialsProvider delegate) {
        this.credentialProviderDelegate = Objects.requireNonNull(delegate, "AWS credentials provider must not be null");
    }
    
    @Override
    public boolean isValid() {
        try {
            credentialProviderDelegate.resolveCredentials();
            return true;
        } catch (Exception e) {
            return false;
        }
    }
    
    @Override
    public Optional<Instant> getExpiration() {
        try {
            AwsCredentials credentials = credentialProviderDelegate.resolveCredentials();
            if (credentials instanceof AwsSessionCredentials) {
                return credentials.expirationTime();
            }
            return Optional.empty();
        } catch (Exception e) {
            return Optional.empty();
        }
    }
    
}

