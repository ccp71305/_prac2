package com.inttra.mercury.cloudsdk.database.config;

import com.inttra.mercury.cloudsdk.aws.config.AwsCredentialsProviderWrapper;
import com.inttra.mercury.cloudsdk.aws.config.AwsRegionWrapper;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.regions.providers.DefaultAwsRegionProviderChain;

import java.net.URI;

/**
 * Reusable base configuration for DynamoDB that client applications can embed in their
 * Dropwizard/YAML application configuration. Provides a helper to convert into a
 * {@link DynamoDbClientConfig.Builder}.
 */
@Data
@Slf4j
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class BaseDynamoDbConfig {
    /** Environment name used as a table prefix (e.g., "inttra2_prod_auth"). */
    @NotBlank
    private String environment;

    @NotNull
    @Min(1)
    private Long readCapacityUnits;

    @NotNull
    @Min(1)
    private Long writeCapacityUnits;

    /** AWS region id like "us-east-1". Optional; DynamoDbClientConfig validation may require it. */
    private String region;

    /** Optional endpoint override for local development (e.g., "http://localhost:8000"). */
    private String endpointOverride;

    private boolean sseEnabled;

    /**
     * Convert this application-level config into a pre-populated DynamoDbClientConfig.Builder.
     * The returned builder is not validated/built; callers can further customize it before calling build().
     */
    public DynamoDbClientConfig.Builder toClientConfigBuilder() {
        final DynamoDbClientConfig.Builder builder = DynamoDbClientConfig.builder()
            .readCapacityUnits(this.readCapacityUnits)
            .writeCapacityUnits(this.writeCapacityUnits)
            .tablePrefix(this.environment + "_");
        applyRegion(builder);
        applyDefaultCredentials(builder);
        applyEndpointOverride(builder);
        applyEncryptionConfig(builder);

        return builder;
    }

    private void applyRegion(final DynamoDbClientConfig.Builder builder) {
        try {
            final DefaultAwsRegionProviderChain provider = new DefaultAwsRegionProviderChain();
            final Region resolved = provider.getRegion();
            if (resolved != null) {
                final String resolvedId = resolved.id();
                builder.region(AwsRegionWrapper.of(resolvedId));
                log.info("Resolved AWS region from DefaultAwsRegionProviderChain: {}", resolvedId);
                return;
            }
        } catch (Exception e) {
            log.debug("DefaultAwsRegionProviderChain failed to resolve region: {}", e.getMessage());
        }

        // Fallback to configured region if provider chain didn't resolve one
        if (this.region != null && !this.region.isEmpty()) {
            builder.region(AwsRegionWrapper.of(this.region));
            log.info("Using region from BaseDynamoDbConfig: {}", this.region);
            return;
        }

        // Fail fast: region is mandatory
        log.error("Unable to resolve AWS region from DefaultAwsRegionProviderChain and no region provided in BaseDynamoDbConfig");
        throw new IllegalStateException("AWS region could not be resolved via DefaultAwsRegionProviderChain and no region configured in BaseDynamoDbConfig");
    }

    private void applyDefaultCredentials(final DynamoDbClientConfig.Builder builder) {
        try {
            final DefaultCredentialsProvider defaultCreds = DefaultCredentialsProvider.create();
            final AwsCredentialsProviderWrapper wrapper = AwsCredentialsProviderWrapper.of(defaultCreds);
            if (wrapper == null || !wrapper.isValid()) {
                log.error("DefaultCredentialsProvider did not provide valid credentials");
                throw new IllegalStateException("Default AWS credentials provider did not resolve valid credentials");
            }
            builder.credentialsProvider(wrapper);
            log.info("Using DefaultCredentialsProvider for DynamoDbClientConfig");
        } catch (Exception e) {
            log.error("Failed to create or validate DefaultCredentialsProvider: {}", e.getMessage());
            throw new IllegalStateException("Failed to resolve AWS credentials via DefaultCredentialsProvider", e);
        }
    }

    private void applyEndpointOverride(final DynamoDbClientConfig.Builder builder) {
        if (this.endpointOverride != null && !this.endpointOverride.isEmpty()) {
            builder.endpointOverride(URI.create(this.endpointOverride));
            log.info("Using endpoint override for DynamoDbClientConfig: {}", this.endpointOverride);
        }
    }

    private void applyEncryptionConfig(final DynamoDbClientConfig.Builder builder) {
        if (this.sseEnabled) {
            // set default table encryption to AWS_MANAGED if SSE is requested; callers can override
            builder.tableEncryptionConfig(TableEncryptionConfig.builder()
                .encryptionType(TableEncryptionConfig.EncryptionType.AWS_MANAGED)
                .build());
            log.info("Enabled default AWS-managed table encryption because sseEnabled is true");
        }
    }
}
