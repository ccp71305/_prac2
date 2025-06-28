package com.inttra.mercury.cloudsdk.aws.module;

import com.amazonaws.auth.AWSCredentialsProvider;
import com.amazonaws.auth.DefaultAWSCredentialsProviderChain;
import com.amazonaws.regions.AwsRegionProvider;
import com.amazonaws.regions.DefaultAwsRegionProviderChain;
import com.amazonaws.util.StringUtils;
import com.google.common.base.Supplier;
import com.google.inject.AbstractModule;
import com.inttra.mercury.cloudsdk.config.ElasticSearchServiceConfig;
import com.inttra.mercury.cloudsdk.elasticsearch.JestClientBuilder;
import com.inttra.mercury.cloudsdk.elasticsearch.JestClientRetryHandler;
import io.dropwizard.core.setup.Environment;
import io.searchbox.client.JestClient;
import io.searchbox.client.JestClientFactory;
import io.searchbox.client.config.HttpClientConfig;
import org.apache.http.client.HttpRequestRetryHandler;
import org.apache.http.impl.client.HttpClientBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vc.inreach.aws.request.AWSSigner;
import vc.inreach.aws.request.AWSSigningRequestInterceptor;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 *
 */
public class JestModule extends AbstractModule {

	private static final Logger logger = LoggerFactory.getLogger(JestModule.class);
	
    ElasticSearchServiceConfig config;

    public JestModule(ElasticSearchServiceConfig config) {
        this.config = config;
    }

    @Override
    protected void configure() {
    	bind(JestClient.class).toInstance(newClient(config));
    }
    
    public static final JestClient newClient(ElasticSearchServiceConfig config) {
    	if (StringUtils.isNullOrEmpty(config.getUsername())) {
    		return newAwsSigningClient(config.getEndpointUrl(),
    				config.getRegion(),
    				config.getService(),
    				config.getConnTimeoutMillis(),
    				config.getReadTimeoutMillis(),
    				new JestClientRetryHandler(config.getMaxRetries()));
    	}
    	else {
    		return newUsernamePasswordClient(config.getEndpointUrl(),
    				config.getUsername(),
    				config.getPassword(),
    				config.getConnTimeoutMillis(),
    				config.getReadTimeoutMillis(),
    				new JestClientRetryHandler(config.getMaxRetries()));
    	}
    }
    
    public static final JestClient newAwsSigningClient(String endpointUrl, String region, String service, 
    		int connTimeoutMillis, int readTimeoutMillis, HttpRequestRetryHandler retryHandler) {
        final Supplier<LocalDateTime> clock = () -> LocalDateTime.now(ZoneOffset.UTC);
        AWSCredentialsProvider awsCredentialsProvider = new DefaultAWSCredentialsProviderChain();
		AwsRegionProvider regionProvider = new DefaultAwsRegionProviderChain();
		String regionOrDefault = StringUtils.isNullOrEmpty(region) ? regionProvider.getRegion() : region;
        final AWSSigner awsSigner = new AWSSigner(awsCredentialsProvider, 
        		regionOrDefault, service, clock);
        final AWSSigningRequestInterceptor requestInterceptor =
                new AWSSigningRequestInterceptor(awsSigner);
        final JestClient client = new JestClientBuilder(requestInterceptor, 
        		endpointUrl, retryHandler).getJestClient();
        
        logger.info(String.format("Created client with endpoint %s, signer %s, region %s", endpointUrl, 
        		awsCredentialsProvider.getCredentials().getAWSAccessKeyId(),
        		regionOrDefault));

        return client;
        
    }
    
    public static final JestClient newUsernamePasswordClient(String endpointUrl, String username, String password,
    		int connTimeoutMillis, int readTimeoutMillis, HttpRequestRetryHandler retryHandler) {

    	JestClientFactory factory = new JestClientFactory() {
    		@Override
    		protected HttpClientBuilder configureHttpClient(HttpClientBuilder builder) {
                if (retryHandler != null) {
                	builder.setRetryHandler(retryHandler);
                }
                return builder;
            }
    	};

    	factory.setHttpClientConfig(new HttpClientConfig.Builder(endpointUrl)
    			.defaultCredentials(username, password)
    			.connTimeout(connTimeoutMillis)
    			.readTimeout(readTimeoutMillis)
    			.build());

    	JestClient client = factory.getObject();

    	logger.info(String.format("Created client with endpoint %s, username %s", endpointUrl, username));

    	return client;
    }

    public static JestModule generator(ElasticSearchServiceConfig config, Environment environment) {
        return new JestModule(config);
    }
}
