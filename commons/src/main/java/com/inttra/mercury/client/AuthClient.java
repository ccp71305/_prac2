package com.inttra.mercury.client;

import com.google.common.base.Strings;
import com.google.inject.Inject;
import com.inttra.mercury.auth.model.Token;
import com.inttra.mercury.config.ServiceDefinition;
import lombok.extern.slf4j.Slf4j;

import jakarta.inject.Named;
import jakarta.inject.Singleton;
import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.Invocation;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.GenericType;
import java.util.List;

import static jakarta.ws.rs.core.MediaType.APPLICATION_JSON;

@Singleton
@Slf4j
public class AuthClient {

    private final String SERVICE_KEY = "auth";
    private static final String AUTHORIZATION_STR = "Authorization";
    private static final String OTT_URI_FORMAT = "ott/%s";
    private static final String SSO_AUTH_PROVIDERS = "sso/authproviders";

    private final ServiceDefinition definition;
    private final Client client;
    private Token token;

    @Inject
    public AuthClient(Client client,
                      @Named(SERVICE_KEY) ServiceDefinition definition) {
        this.client = client;
        this.definition = definition;
        this.token = null;
    }

    public synchronized Token getToken() {
        if (token == null || !token.isValid()) {
            token = newToken();
        }
        return token;
    }

    private Token newToken() {
        final WebTarget target = client.target(definition.getUri());
        final Invocation.Builder invocation = target.request()
                .header("grant_type", "client_credentials")
                .header("client_id", definition.getClientId())
                .header("client_secret", definition.getClientSecret());
        final Token token = invocation.get(Token.class);
        return token;
    }

    public Token getOneTimeToken(String token, String userId) {
        String uri = definition.getUri();
        if(!uri.endsWith("/")) {
            uri = uri + "/";
        }

        uri = uri + String.format(OTT_URI_FORMAT, userId);
        final WebTarget webTarget = client.target(uri);
        final Invocation.Builder invocation = prepareAuthenticatedRequest(webTarget, token);
        return invocation.get(Token.class);
    }

    public List<String> getAuthProviderNames(String token) {
        String uri = definition.getUri();
        uri = uri.endsWith("/") ? uri + SSO_AUTH_PROVIDERS : uri + "/" + SSO_AUTH_PROVIDERS;
        final WebTarget webTarget = client.target(uri);
        final Invocation.Builder invocation = prepareAuthenticatedRequest(webTarget, token);
        return invocation.get(new GenericType<List<String>>(){});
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
}
