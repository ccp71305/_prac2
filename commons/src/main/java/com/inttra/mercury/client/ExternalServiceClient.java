package com.inttra.mercury.client;

import com.codahale.metrics.annotation.Timed;
import com.google.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.ServerErrorException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.client.Invocation;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.MultivaluedMap;
import java.net.SocketTimeoutException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

@Slf4j
public class ExternalServiceClient {
    private final Client client;
    private int retryCount;
    private final int DEFAULT_RETRY = 1;
    private final int DEFAULT_RETRY_MAX = 5; // Max value as fail safe

    @Inject
    public ExternalServiceClient(Client client) {
        this.client = client;
        this.retryCount = DEFAULT_RETRY ;
    }

    public void setRetryCount(int retryCount) {
        if(retryCount <=0 || retryCount > DEFAULT_RETRY_MAX) {
            throw new IllegalArgumentException("Retry has to be number between 1 to 5 (max)");
        }
        this.retryCount = retryCount;
    }

    public  <T, P> Optional<T> get(final String url, final MultivaluedMap<String, P> params, final MultivaluedMap<String, Object> headers, final GenericType<T> response) {
        return restInternalCall (url, params, headers, (request) -> request.get(response));
    }

    public  <T, P> Optional<T> get(final String url, final MultivaluedMap<String, P> params, final MultivaluedMap<String, Object> headers, final Class<T> response) {
        return restInternalCall(url, params, headers, (request) -> request.get(response));
    }

    public void delete(final String url) {
        restInternalCall(url, null, null, (request) -> request.delete());
    }

    public <T, P> T put(final String url, final Entity payload, final MultivaluedMap<String, P> params, final MultivaluedMap<String, Object> headers, final GenericType<T> response) {
        return restInternalCall(url, params, headers, (request) -> request.put(payload, response)).orElse(null);
    }

    public <T, P> T put(final String url, final Entity payload, final MultivaluedMap<String, P> params, final MultivaluedMap<String, Object> headers, final Class<T> response) {
        return restInternalCall(url, params, headers, (request) -> request.put(payload, response)).orElse(null);
    }

    public <T, P> T post(final String url, final Entity payload, final MultivaluedMap<String, P> params, final MultivaluedMap<String, Object> headers, final GenericType<T> response) {
        return restInternalCall(url, params, headers, (request) -> request.post(payload, response)).orElse(null);
    }

    public <T, P> T post(final String url, final Entity payload, final MultivaluedMap<String, P> params, final MultivaluedMap<String, Object> headers, final Class<T> response) {
        return restInternalCall(url, params, headers, (request) -> request.post(payload, response)).orElse(null);
    }

    private <P> WebTarget prepareWebTarget(final String url,
                                           final MultivaluedMap<String, P> params) {
        WebTarget target = client.target(url);
        if (params != null) {
            for (Map.Entry<String, List<P>> entry : params.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null && !entry.getValue().isEmpty()) {
                    for (P value : entry.getValue()) {
                        target = target.queryParam(entry.getKey(), value);
                    }
                }
            }
        }
        return target;
    }

    /*
     Add headers
     */
    private Invocation.Builder prepareAuthenticatedRequest(final WebTarget webTarget, final MultivaluedMap<String, Object> headers) {
        return headers != null ? webTarget.request().headers(headers) : webTarget.request();
    }

    @Timed
    private <T, P> Optional<T> restInternalCall(final String path,
                                                final MultivaluedMap<String, P> params,
                                                final MultivaluedMap<String, Object> headers,
                                                final Function<Invocation.Builder, T> function) {
        final WebTarget webTarget = prepareWebTarget(path, params);
        final Invocation.Builder preparedRequest = prepareAuthenticatedRequest(webTarget, headers);
        Exception lastException = null;
        for (int i = 0; i < retryCount; i++) {
            try {
                T response = function.apply(preparedRequest);
                return Optional.ofNullable(response);
            } catch (ProcessingException pe) {
                if (pe.getCause() instanceof SocketTimeoutException) {
                    log.info("SocketTimeOutException occurred while calling following service: " + webTarget.getUri().toString() + ": " + pe.getMessage());
                } else {
                    //Retry for now.
                    log.error("ProcessingException occurred while calling following service: " + webTarget.getUri().toString() + ": " + pe.getMessage());
                }
                lastException = pe;
            } catch (ServerErrorException wae) {
                log.info("ServerErrorException occurred while calling following service: " + webTarget.getUri().toString() + ": " + wae.getMessage());
                lastException = wae;
            } catch (NotFoundException wae) {
                log.info("NotFoundException occurred while calling following service: " + webTarget.getUri().toString() + ": " + wae.getMessage());
                return Optional.empty();
            } catch (WebApplicationException wae) {
                log.error("WebApplicationException occurred while calling following service: " + webTarget.getUri().toString(), wae);
                throw wae;
            }
        }

        //exhausted retries throw InternalServer Exception.
        throw new RuntimeException("Could not connect / retrieve " + path  + " from network after "+ retryCount +" retries.", lastException);
    }
}
