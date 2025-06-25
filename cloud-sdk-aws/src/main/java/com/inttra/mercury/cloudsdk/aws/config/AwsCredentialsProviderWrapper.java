package com.inttra.mercury.cloudsdk.aws.config;

import com.inttra.mercury.cloudsdk.config.CredentialsProvider;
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
    
    @Override
    public String getAccessKeyId() {
        return credentialProviderDelegate.resolveCredentials().accessKeyId();
    }
    
    @Override
    public String getSecretAccessKey() {
        return credentialProviderDelegate.resolveCredentials().secretAccessKey();
    }
    
    @Override
    public String getSessionToken() {
        AwsCredentials credentials = credentialProviderDelegate.resolveCredentials();
        if (credentials instanceof AwsSessionCredentials) {
            return ((AwsSessionCredentials) credentials).sessionToken();
        }
        return null;
    }
    
    @Override
    public boolean hasSessionToken() {
        return credentialProviderDelegate.resolveCredentials() instanceof AwsSessionCredentials;
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AwsCredentialsProviderWrapper that = (AwsCredentialsProviderWrapper) o;
        return Objects.equals(credentialProviderDelegate, that.credentialProviderDelegate);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(credentialProviderDelegate);
    }
    
    public static AwsCredentialsProviderWrapper of(AwsCredentialsProvider delegate) {
        return new AwsCredentialsProviderWrapper(delegate);
    }
}

