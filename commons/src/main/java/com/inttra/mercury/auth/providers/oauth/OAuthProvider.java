package com.inttra.mercury.auth.providers.oauth;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.base.Strings;
import com.google.inject.Inject;
import com.inttra.mercury.auth.model.InttraPrincipal;
import com.inttra.mercury.auth.model.Token;
import com.inttra.mercury.auth.model.User;
import com.inttra.mercury.config.ApplicationConfiguration;
import lombok.extern.slf4j.Slf4j;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.Invocation;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.apache.commons.lang3.StringUtils;

/**
 *
 */
@Slf4j
public class OAuthProvider {

    public static final int HTTP_SUCCESS_RETURN_CODE = 200;
    public static final int HTTP_FORBIDDEN_RETURN_CODE = 403;

    private Client jerseyClient;

    private final String oauthTokenValidationUri;
    private final String getUserInfoUri;
    private final String inttraPrincipalURL;

    private static final String PRINCIPAL_TYPE_USER = "user";
    private static final String PRINCIPAL_TYPE_CLIENT = "client";

    private ObjectMapper objectMapper = new ObjectMapper();

    @Inject
    public OAuthProvider(Client jerseyClient, ApplicationConfiguration applicationConfiguration) {
        this.jerseyClient = jerseyClient;
        this.oauthTokenValidationUri = applicationConfiguration.getSecurityResources().getOauthTokenValidationUri();
        this.getUserInfoUri = applicationConfiguration.getSecurityResources().getUserInfoUri();
        this.inttraPrincipalURL = applicationConfiguration.getSecurityResources().getUserPrincipalUri();
    }

    public Token validateToken(String authToken, String rootPath) {
        if (!Strings.isNullOrEmpty(authToken)) {
            WebTarget webResource = jerseyClient.target(oauthTokenValidationUri);
            Invocation.Builder invocationBuilder = webResource.request(MediaType.APPLICATION_JSON_TYPE)
                    .header("Authorization", authToken).header("rootPath", rootPath);
            Response response = invocationBuilder.get();

            if (response.getStatus() == HTTP_SUCCESS_RETURN_CODE) {
                Token token = response.readEntity(Token.class);
                if (null == token || !token.isValid()) {
                    log.error("Token Validation Failed");
                    throw new WebApplicationException(Response.Status.UNAUTHORIZED);
                } else {
                    return token;
                }
            } else if (response.getStatus() == HTTP_FORBIDDEN_RETURN_CODE) {
                response.close();
                throw new WebApplicationException(Response.Status.FORBIDDEN);
            } else {
                response.close();
                throw new WebApplicationException(Response.Status.UNAUTHORIZED);
            }
        } else {
            throw new WebApplicationException(Response.Status.UNAUTHORIZED);
        }
    }

    public Token getToken(String authToken, String rootPath) {
        if (!Strings.isNullOrEmpty(authToken)) {
            try {
                WebTarget webResource = jerseyClient.target(oauthTokenValidationUri);
                Invocation.Builder invocationBuilder = webResource.request(MediaType.APPLICATION_JSON_TYPE)
                        .header("Authorization", authToken).header("rootPath", rootPath);
                Response response = invocationBuilder.get();
                return response.readEntity(Token.class);
            } catch (Exception ex) {
                log.error("getToken Failed", ex);
                return null;
            }
        }
        return null;
    }

    public User getUserInfo(String accessToken) {
        WebTarget webResource = jerseyClient.target(getUserInfoUri);
        Invocation.Builder invocationBuilder = webResource.request(MediaType.APPLICATION_JSON_TYPE).header("Authorization", accessToken);
        Response response = invocationBuilder.get();

        if (response.getStatus() == HTTP_SUCCESS_RETURN_CODE) {
            return response.readEntity(User.class);
        } else {
            response.close();
            log.error("Load User Exception: " + response.getStatus());
            throw new WebApplicationException(Response.Status.NOT_FOUND);
        }
    }

    public <T extends InttraPrincipal> T getInttraPrincipal(String accessToken, Class<T> clazz, String sudoCompanyId, String sudoModule) {
        WebTarget webResource = jerseyClient.target(inttraPrincipalURL);
        Invocation.Builder invocationBuilder = webResource.request(MediaType.APPLICATION_JSON_TYPE).header("Authorization", accessToken);

        if (!Strings.isNullOrEmpty(sudoCompanyId) && !Strings.isNullOrEmpty(sudoModule)) {
            invocationBuilder = webResource.request(MediaType.APPLICATION_JSON_TYPE)
                    .header("Authorization", accessToken)
                    .header("sudoCompanyId", sudoCompanyId)
                    .header("sudoModule", sudoModule);
        }

        Response response = invocationBuilder.get();

        if (response.getStatus() == HTTP_SUCCESS_RETURN_CODE) {
            return response.readEntity(clazz);
        } else {
            response.close();
            log.error("Load User Exception: " + response.getStatus());
            throw new WebApplicationException(response.getStatus());
        }
    }


    public InttraPrincipal getInttraPrincipal(String accessToken, String rootPath, String sudoCompanyId, String sudoModule, String e2ProxyLoginName) {
        WebTarget webResource = jerseyClient.target(inttraPrincipalURL);
        Invocation.Builder invocationBuilder = webResource.request(MediaType.APPLICATION_JSON_TYPE).header("Authorization", accessToken);

        if (!Strings.isNullOrEmpty(sudoCompanyId) && !Strings.isNullOrEmpty(sudoModule)) {
            invocationBuilder = webResource.request(MediaType.APPLICATION_JSON_TYPE)
                    .header("Authorization", accessToken)
                    .header("sudoCompanyId", sudoCompanyId)
                    .header("sudoModule", sudoModule)
                    .header("rootPath", rootPath);
        }
        if (StringUtils.isNotBlank(e2ProxyLoginName)) {
            invocationBuilder.header("e2ProxyLoginName", e2ProxyLoginName);
        }

        Response response = invocationBuilder.get();

        if (response.getStatus() == HTTP_SUCCESS_RETURN_CODE) {
            return getInttraPrincipalFromJson(response.readEntity(JsonNode.class));
        } else {
            response.close();
            log.error("Load User Exception: " + response.getStatus());
            throw new WebApplicationException(response.getStatus());
        }
    }

    private InttraPrincipal getInttraPrincipalFromJson(JsonNode jsonNode) {

        try {
            String principalType =  jsonNode.get("principalType").asText();
            switch (principalType.toLowerCase()) {
                case PRINCIPAL_TYPE_USER:
                    return objectMapper.treeToValue(jsonNode, User.class);

                case PRINCIPAL_TYPE_CLIENT:
                    return objectMapper.treeToValue(jsonNode, com.inttra.mercury.auth.model.Client.class);

                default:
                    throw new WebApplicationException("Invalid principal type");
            }
        } catch (JsonProcessingException jpe) {
            throw new WebApplicationException("Invalid principal type", jpe);
        }

    }

}
