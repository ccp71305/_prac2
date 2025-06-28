package com.inttra.mercury.cloudsdk.elasticsearch;

import org.apache.http.HttpRequest;
import org.apache.http.client.HttpRequestRetryHandler;
import org.apache.http.client.protocol.HttpClientContext;
import org.apache.http.protocol.HttpContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class JestClientRetryHandler implements HttpRequestRetryHandler {

	private static final Logger logger = LoggerFactory.getLogger(JestClientRetryHandler.class);
	
	private int maxRetries;
	
	public JestClientRetryHandler(int maxRetries) {
		this.maxRetries = maxRetries;
	}
	
	@Override
	public boolean retryRequest(IOException exception, int count, HttpContext httpContext) {
		HttpClientContext httpClientContext = HttpClientContext.adapt(httpContext);
		HttpRequest request = httpClientContext.getRequest();
		if (count <= maxRetries) {
			logger.warn(String.format("Retry %d/%d for %s", count, maxRetries, request.getRequestLine()));
			try {
				Thread.sleep(1000 * (long)Math.pow(2, count - 1));
			}
			catch (InterruptedException e) {
				// ignore
			}
			return true;
		}
		else {
			logger.error(String.format("%s failed after %d retries: %s", request.getRequestLine(), count, exception.getMessage()), exception);
			return false;
		}
	}


}
