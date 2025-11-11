package com.inttra.mercury.auth;

import com.google.common.base.Strings;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.inttra.mercury.auth.model.InttraPrincipal;
import com.inttra.mercury.auth.model.Token;
import com.inttra.mercury.auth.providers.oauth.OAuthProvider;
import lombok.extern.slf4j.Slf4j;

import jakarta.annotation.Priority;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.PreMatching;
import jakarta.ws.rs.core.Cookie;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import java.security.Principal;
import java.util.Arrays;
import java.util.List;

@Singleton
@PreMatching
@Priority(2)
@Slf4j
public class AuthenticationFilter implements ContainerRequestFilter {

    public static final String TOKEN_TYPE_BEARER = "Bearer";
    private static final String TOKEN_COOKIE_KEY_STR = "TOKEN";
    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final List<String> exemptedUrlList = getExemptedPathList();

    private OAuthProvider oAuthProvider;
    private MercuryAuthorizer mercuryAuthorizer;

    @Inject
    public AuthenticationFilter(MercuryAuthorizer mercuryAuthorizer, OAuthProvider oAuthProvider) {
        this.mercuryAuthorizer = mercuryAuthorizer;
        this.oAuthProvider = oAuthProvider;
    }


    @Override
    public void filter(ContainerRequestContext containerRequestContext) {
        String path = containerRequestContext.getUriInfo().getRequestUri().getPath();
        String rootPath = path.split("/")[1];

        setTokenFromCookie(containerRequestContext);

        // TODO : Change to DynamicFeature or equivalent (Annotation based)
        // TODO: make ui-configuration webservice auth protected
        if (isExemptedPath(containerRequestContext, path)) {
            return;
        }

        // get authtoken from Authorization Headers
        String authToken = containerRequestContext.getHeaderString("Authorization");
        String e2ProxyLoginName = containerRequestContext.getHeaderString("iv-user");
        if(!Strings.isNullOrEmpty(authToken)) {
            authToken = authToken.contains(TOKEN_TYPE_BEARER) ? authToken.substring(6).trim() : authToken;
        }

        if(isSamlIntegrationPath(path)) {
            /**
             * Bypass authcheck on following scenarios.
             * 1. authtoken is empty (required from external SP)
             * 2. authtoken is present but Token is either null or not valid.(Token expired, should be redirected to login page).
             */

            if(Strings.isNullOrEmpty(authToken)) {
                return;
            } else {
                Token token = oAuthProvider.getToken(authToken, rootPath);
                if(token == null || !token.isValid()) {
                    return;
                }
            }

        }

        String sudoCompanyId = containerRequestContext.getHeaderString("sudoCompanyId");
        String sudoModule = containerRequestContext.getHeaderString("sudoModule");

        if (!Strings.isNullOrEmpty(authToken)) {
            SecurityContext securityContext = createSecurityContext(oAuthProvider.getInttraPrincipal(authToken, path, sudoCompanyId, sudoModule,e2ProxyLoginName));
            containerRequestContext.setSecurityContext(securityContext);
        } else {
            throw new WebApplicationException(Response.Status.UNAUTHORIZED);
        }
    }

    /**
     * The below list of urls are for Saml integration, which in the first attempt may not
     * have authtoken. Application (API endpoint) will redirect them to login page.
     * Once authenticated, they will return this filter with auth token.
     * @param path
     * @return
     */
    private boolean isSamlIntegrationPath(String path) {
        if ("/auth/saml/idp/redirect/singlelogout".equals(path)
                || "/auth/saml/idp/post/singlelogout".equals(path)
                || "/auth/saml/idp/redirect/singlesignonservice".equals(path)
                || "/auth/saml/idp/post/singlesignonservice".equals(path)
                || "/auth/saml/idp/singlesignonservice".equals(path)) {
            return true;
        }
        return false;
    }

    private boolean isExemptedPath(ContainerRequestContext containerRequestContext, String path) {

        if ("OPTIONS".equalsIgnoreCase(containerRequestContext.getMethod())) {
            return true;
        }

        if (path != null && !path.isEmpty()) {
            if (exemptedUrlList.contains(path.toLowerCase())) {
                return true;
            }

            String basePath = containerRequestContext.getUriInfo().getBaseUri().getPath();
            String appPath = path.substring(basePath.length());
            if ("services/ping".equals(appPath) || "services/version".equals(appPath)
                    || "services/ping/".equals(appPath) || "services/version/".equals(appPath)
                    || "swagger.json".equals(appPath)) {
                return true;
            }
        }

        return false;
    }


    private SecurityContext createSecurityContext(InttraPrincipal inttraPrincipal) {
        return new SecurityContext() {
            @Override
            public Principal getUserPrincipal() {
                return inttraPrincipal;
            }

            @Override
            public boolean isUserInRole(String role) {
                return mercuryAuthorizer.authorize(inttraPrincipal, role);
            }

            @Override
            public boolean isSecure() {
                return false;
            }

            @Override
            public String getAuthenticationScheme() {
                return SecurityContext.BASIC_AUTH;
            }
        };
    }

    /**
     * Get exempted path list.
     * Note: All the urls should be in lower case.
     * @return
     */
    private static List<String> getExemptedPathList() {
        return Arrays.asList(
                "/auth",
                "/auth/login",
                "/auth/authorize",
                "/auth/e2proxyflag",
                "/auth/validate",
                "/auth/token",
                "/auth/users/activate",
                "/auth/users/password/reset",
                "/auth/users/password/change",
                "/auth/users/password/validate",
                "/network/ui-configuration/chatbot-config",
                "/auth/saml/idp/metadata",
                "/auth/saml/sp/metadata",
                "/auth/saml/sp/sendauthnrequest",
                "/auth/saml/sp/post/assertionconsumerservice",
                "/auth/saml/sp/post/singlelogout",
                "/auth/saml/sp/redirect/singlelogout",
                "/auth/saml/metadata/issamlhost",
                "/auth/sso/mappedurl",
                "/auth/sso/usersession",
                "/auth/validate-user",
                "/auth/principal",
                "/auth/sso/oauth2/oid",
                "/network/ui-configuration/rum-config",
                "/network/monitoring/status/current"
                );
    }

    private void setTokenFromCookie(ContainerRequestContext containerRequestContext) {
        if(Strings.isNullOrEmpty(containerRequestContext.getHeaderString(AUTHORIZATION_HEADER))) {
            if(containerRequestContext.getCookies() != null) {
                Cookie tokenCookie = containerRequestContext.getCookies().getOrDefault(TOKEN_COOKIE_KEY_STR, null);
                if(tokenCookie != null && !Strings.isNullOrEmpty(tokenCookie.getValue())) {
                    containerRequestContext.getHeaders().add(AUTHORIZATION_HEADER, tokenCookie.getValue());
                }
            }
        }
    }
}
