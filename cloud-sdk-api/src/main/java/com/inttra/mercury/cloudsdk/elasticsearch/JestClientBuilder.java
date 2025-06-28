package com.inttra.mercury.cloudsdk.elasticsearch;

import io.searchbox.client.JestClient;
import io.searchbox.client.config.HttpClientConfig;
import org.apache.http.HttpRequestInterceptor;
import org.apache.http.client.HttpRequestRetryHandler;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.impl.nio.client.HttpAsyncClientBuilder;
import vc.inreach.aws.request.AWSSigningRequestInterceptor;


public class JestClientBuilder {

    private final AWSSigningRequestInterceptor requestInterceptor;
    private final String endpointURL;
    private final HttpRequestRetryHandler retryHandler;

    public JestClientBuilder(AWSSigningRequestInterceptor requestInterceptor, String endpointURL) {
    	this(requestInterceptor, endpointURL, null);
    }

    public JestClientBuilder(AWSSigningRequestInterceptor requestInterceptor, String endpointURL, HttpRequestRetryHandler retryHandler){
        this.requestInterceptor = requestInterceptor;
        this.endpointURL = endpointURL;
        this.retryHandler = retryHandler;
    }

    public JestClient getJestClient() {
        final io.searchbox.client.JestClientFactory factory = new io.searchbox.client.JestClientFactory() {
            @Override
            protected HttpClientBuilder configureHttpClient(HttpClientBuilder builder) {
                final HttpRequestInterceptor removeDeleteMethodContentLengthHeaderRequestInterceptor = (request, context) ->  {
                    if((request.getRequestLine() != null) && ("DELETE".equals(request.getRequestLine().getMethod()))) {
                        request.removeHeaders("Content-Length");
                    }
                };
                builder.addInterceptorLast(removeDeleteMethodContentLengthHeaderRequestInterceptor);
                builder.addInterceptorLast(requestInterceptor);
                if (retryHandler != null) {
                	builder.setRetryHandler(retryHandler);
                }
                return builder;
            }

            @Override
            protected HttpAsyncClientBuilder configureHttpClient(HttpAsyncClientBuilder builder) {
                builder.addInterceptorLast(requestInterceptor);
                return builder;
            }
        };

        factory.setHttpClientConfig(new HttpClientConfig
                .Builder(endpointURL)
                .multiThreaded(true)
                //Per default this implementation will create no more than 2 concurrent connections per given route
                //.defaultMaxTotalConnectionPerRoute(<YOUR_DESIRED_LEVEL_OF_CONCURRENCY_PER_ROUTE>)
                // and no more 20 connections in total
                //.maxTotalConnection(<YOUR_DESIRED_LEVEL_OF_CONCURRENCY_TOTAL>)
                .readTimeout(15000)
                .connTimeout(7500)
                .build());
        return factory.getObject();
    }
}
