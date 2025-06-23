package com.inttra.mercury.cloudsdk.email.factory;

import com.inttra.mercury.cloudsdk.aws.config.AwsCredentialsProviderWrapper;
import com.inttra.mercury.cloudsdk.aws.config.AwsRegionWrapper;
import com.inttra.mercury.cloudsdk.email.api.EmailService;
import com.inttra.mercury.cloudsdk.email.api.TemplateService;
import com.inttra.mercury.cloudsdk.email.config.AwsSesEmailConfig;
import com.inttra.mercury.cloudsdk.email.impl.HandlebarsTemplateServiceImpl;
import com.inttra.mercury.cloudsdk.email.impl.SesEmailServiceImpl;
import com.inttra.mercury.cloudsdk.email.legacy.api.EmailTemplatesLoader;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sesv2.SesV2Client;
import software.amazon.awssdk.services.sesv2.SesV2ClientBuilder;

import static com.inttra.mercury.cloudsdk.email.constants.EmailContants.AWS_SES_CONFIG_MUST_NOT_BE_NULL;

/**
 * A utility class for creating and configuring email service clients specific to AWS SES.
 *
 * <p>This class provides factory methods to simplify the initialization and setup
 * of {@link EmailService} instances for interacting with Amazon SES email services.</p>
 *
 * <p>Key features:</p>
 * <ul>
 *   <li>Factory methods for creating SES clients with custom or default configurations.</li>
 *   <li>Handles validation of configuration objects.</li>
 *   <li>Encapsulates the creation of dependencies required for email services.</li>
 * </ul>
 *
 * <p>Usage:</p>
 * <pre>
 * EmailService emailService = EmailClientFactory.createDefaultSesClient();
 * </pre>
 *
 * <p>Note: This class is final and cannot be extended.</p>
 */
@Slf4j
public final class EmailClientFactory {
    
    private EmailClientFactory() {
        // Static factory methods only, no instantiation allowed.
    }
    
    /**
     * Creates an {@link EmailService} instance configured to interact with Amazon SES.
     * This method initializes key parts such as the SES client, email templating service, and template loader.
     *
     * @param config The configuration object containing AWS SES settings, including region, 
     *               credentials, and other configurations. Must not be null.
     * @return An {@link EmailService} instance set up with the provided configuration, 
     *         ready to send emails using Amazon SES.
     */
    public static EmailService createSesClient(AwsSesEmailConfig config) {
        validateConfig(config);
        
        log.debug("Creating SES client with provided configuration");
        SesV2Client sesClient = createSesV2Client(config);
        TemplateService templateService = new HandlebarsTemplateServiceImpl();
        EmailTemplatesLoader emailTemplatesLoader = new EmailTemplatesLoader();
        
        return new SesEmailServiceImpl(sesClient, templateService, emailTemplatesLoader);
    }
    
    /**
     * Creates a default {@link EmailService} instance using pre-configured settings for Amazon SES.
     * This method initializes the SES client with a default region and default credentials provider.
     *
     * @return A configured {@link EmailService} instance ready for use with Amazon SES.
     */
    public static EmailService createDefaultSesClient() {
        log.info("Creating SES client with default configuration");
        
        AwsSesEmailConfig defaultConfig = AwsSesEmailConfig.builder()
            .region(AwsRegionWrapper.of(String.valueOf(Region.US_EAST_1))) // Set a default region
            .credentialsProvider(AwsCredentialsProviderWrapper.of(DefaultCredentialsProvider.create())) // Set default credentials provider
            .build();
        return createSesClient(defaultConfig);
    }
    
    /**
     * Creates and configures an instance of {@link SesV2Client} to interact with the Amazon Simple Email Service (SES) 
     * V2 API based on the provided configuration.
     *
     * @param config An instance of {@link AwsSesEmailConfig} containing the settings for region, credentials provider,
     *               optional endpoint override, and client execution timeout. Must not be null.
     * @return A configured {@link SesV2Client} instance ready for use with Amazon SES V2 API.
     */
    private static SesV2Client createSesV2Client(AwsSesEmailConfig config) {
        SesV2ClientBuilder builder = SesV2Client.builder()
            .region(config.getRegion().getRegionDelegate())
            .credentialsProvider(config.getCredentialsProvider().getCredentialProviderDelegate());
        
        if (config.getEndpointOverride() != null) {
            builder.endpointOverride(config.getEndpointOverride());
        }
        
        builder.overrideConfiguration(overrideBuilder -> {
            if (config.getClientExecutionTimeout() != null) {
                overrideBuilder.apiCallTimeout(config.getClientExecutionTimeout());
                overrideBuilder.apiCallAttemptTimeout(config.getClientExecutionTimeout());
            }
        });
        
        return builder.build();
    }
    
    private static void validateConfig(AwsSesEmailConfig config) {
        if (config == null) {
            throw new IllegalArgumentException(AWS_SES_CONFIG_MUST_NOT_BE_NULL);
        }
    }
}
