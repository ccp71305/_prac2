package com.inttra.mercury.client;

import com.codahale.metrics.annotation.Timed;
import com.google.common.base.Strings;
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

import static jakarta.ws.rs.core.MediaType.APPLICATION_JSON;

/**
 * Service client. Helper class to make rest api calls.
 */
@Slf4j
public class ServiceClient {
    private static final String AUTHORIZATION_STR = "Authorization";
    private final Client client;
    private final AuthClient authClient;

    @Inject
    public ServiceClient(Client client, AuthClient authClient) {
        this.client = client;
        this.authClient = authClient;
    }

    public  <T, U> T post(final String token, final String url, final U payload, final Class<T> response) {
        return restInternalCall(token, url, null, (request) -> request.post(Entity.entity(payload, APPLICATION_JSON), response)).orElse(null);
    }


    public  <T, U> T post(final String url, final U payload, final Class<T> response) {
        return restInternalCall(authClient.getToken().getAccessToken(), url, null, (request) -> request.post(Entity.entity(payload, APPLICATION_JSON), response)).orElse(null);
    }


    public  <T, U> T post(final String token, final String url, final U payload, final GenericType<T> response) {
        return restInternalCall(token, url, null, (request) -> request.post(Entity.entity(payload, APPLICATION_JSON), response)).orElse(null);
    }


    public  <T, U> T post(final String url, final U payload, final GenericType<T> response) {
        return restInternalCall(authClient.getToken().getAccessToken(), url, null, (request) -> request.post(Entity.entity(payload, APPLICATION_JSON), response)).orElse(null);
    }

    /*public void post(final String token, final String url, final Object payload) {
        restInternalCall(token, url,null, (request) -> request.post(Entity.entity(payload, APPLICATION_JSON)));
    }*/

    public void post(final String url, final Object payload) {
        restInternalCall(authClient.getToken().getAccessToken(), url,null, (request) -> request.post(Entity.entity(payload, APPLICATION_JSON)));
    }


    public void put(final String token, final String url, final Object payload) {
        restInternalCall(token, url,null, (request) -> request.put(Entity.entity(payload, APPLICATION_JSON)));
    }


    public void put(final String url, final Object payload) {
        restInternalCall(authClient.getToken().getAccessToken(), url,null, (request) -> request.put(Entity.entity(payload, APPLICATION_JSON)));
    }

    public void delete(final String token, final String url) {
        restInternalCall(token, url, null, (request) -> request.delete());
    }


    public void delete(final String url) {
        restInternalCall(authClient.getToken().getAccessToken(), url, null, (request) -> request.delete());
    }


    public  <T, P> Optional<T> get(final String token, final String url, final MultivaluedMap<String, P> params, final Class<T> response) {
        return restInternalCall(token, url, params, (request) -> request.get(response));
    }


    public  <T, P> Optional<T> get(final String url, final MultivaluedMap<String, P> params, final Class<T> response) {
        return restInternalCall(authClient.getToken().getAccessToken(), url, params, (request) -> request.get(response));
    }

    public  <T, P> Optional<T> get(final String token, final String url, final MultivaluedMap<String, P> params, final GenericType<T> response) {
        return restInternalCall(token, url, params, (request) -> request.get(response));
    }


    public  <T, P> Optional<T> get(final String url, final MultivaluedMap<String, P> params, final GenericType<T> response) {
        return restInternalCall(authClient.getToken().getAccessToken(), url, params, (request) -> request.get(response));
    }


    /*
     Add headers to WebTarget
     */
    private Invocation.Builder prepareAuthenticatedRequest(final WebTarget webTarget, String token) {
        if(Strings.isNullOrEmpty(token)) {
            throw new RuntimeException("Token is missing");
        }
        return webTarget
                .request()
                .header(AUTHORIZATION_STR, " " + token)
                .accept(APPLICATION_JSON);
    }

    /*
    Create webtarget object and add query params(if any)
     */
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
    Rest API Call  GET
     */
    @Timed
    private <T, P> Optional<T> restInternalCall(final String token, final String path,
                                           final MultivaluedMap<String, P> params,
                                           final Function<Invocation.Builder, T> function) {
        final WebTarget webTarget = prepareWebTarget(path, params);
        final Invocation.Builder preparedRequest = prepareAuthenticatedRequest(webTarget, token);
        Exception lastException = null;
        for (int i = 0; i < 3; i++) {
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
        throw new RuntimeException("Could not connect / retrieve " + path  + " from network after 3 retries.", lastException);
    }

}
