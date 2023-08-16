package com.inttra.mercury.auth;

import com.inttra.mercury.auth.model.Token;
import com.inttra.mercury.auth.providers.oauth.OAuthProvider;
import com.inttra.mercury.config.ApplicationConfiguration;
import com.inttra.mercury.config.SecurityResources;
import org.glassfish.jersey.server.ContainerRequest;
import org.glassfish.jersey.server.internal.routing.UriRoutingContext;
import org.joda.time.DateTime;
import org.junit.Before;
import org.junit.Test;

import jakarta.ws.rs.WebApplicationException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Date;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class AuthenticationFilterTest {

    private AuthenticationFilter authenticationFilter;


    private MercuryAuthorizer mercuryAuthorizer;

    private ApplicationConfiguration applicationConfiguration;

    private OAuthProvider oAuthProvider;

    private ContainerRequest mockedRequest;


    @Before
    public void setup() throws URISyntaxException {
        this.mercuryAuthorizer = mock(MercuryAuthorizer.class);
        this.oAuthProvider = mock(OAuthProvider.class);
        this.applicationConfiguration = mock(ApplicationConfiguration.class);

        when(applicationConfiguration.getSecurityResources()).thenReturn(new SecurityResources( "uri", "uri", "uri", "uri", "7", "uri", "7", "", ""));
        this.authenticationFilter = new AuthenticationFilter(mercuryAuthorizer, oAuthProvider);

        this.mockedRequest = mock(ContainerRequest.class);

        UriRoutingContext mockedUriRoutingContext = mock(UriRoutingContext.class);
        URI mockedUri = new URI("/oceanschedules");
        when(mockedUriRoutingContext.getRequestUri()).thenReturn(mockedUri);
        when(mockedUriRoutingContext.getBaseUri()).thenReturn(mockedUri);
        when(mockedRequest.getUriInfo()).thenReturn(mockedUriRoutingContext);
        when(mockedRequest.getMethod()).thenReturn("GET");
        when(mockedRequest.getHeaderString("Authorization")).thenReturn("Bearer TestToken");
    }

    @Test
    public void testFilterNoToken() throws Exception {
        when(applicationConfiguration.getSecurityResources()).thenReturn(new SecurityResources("uri", "uri", "uri", "uri", "7", "uri", "7", "", ""));
        when(mockedRequest.getHeaderString("Authorization")).thenReturn("Bearer ");
        when(mockedRequest.getMethod()).thenReturn("GET");

        boolean exceptionHappens = false;
        try {
            authenticationFilter.filter(mockedRequest);
        } catch (WebApplicationException e) {
            exceptionHappens = true;
        }
        assertTrue (exceptionHappens);
    }

    @Test
    public void testFilter() throws Exception {
        Token token = Token.builder().accessToken("ksadhjfvbladsflsdbf").clientId("2").grantType("client_credentials").tokenExpiryType("InactivityTimeout").tokenTtl( 3600)
              .tokenGeneratedUtc(new Date()).tokenLastAccessUtc(new Date()).build();

        when(applicationConfiguration.getSecurityResources()).thenReturn(new SecurityResources("uri", "uri", "uri", "uri", "7", "uri", "7", "", ""));
        when(oAuthProvider.validateToken("Bearer TestToken", "oceanschedules")).thenReturn(token);
        authenticationFilter.filter(mockedRequest);
    }

    @Test
    public void excludeMetadata() throws URISyntaxException {
        UriRoutingContext mockedUriRoutingContext = mock(UriRoutingContext.class);
        URI mockedUri = new URI("/auth/saml/idp/metadata");
        when(mockedUriRoutingContext.getRequestUri()).thenReturn(mockedUri);
        when(mockedUriRoutingContext.getBaseUri()).thenReturn(mockedUri);
        when(mockedRequest.getUriInfo()).thenReturn(mockedUriRoutingContext);
        authenticationFilter.filter(mockedRequest);
        assertNotNull(mockedRequest);
        assertNull(mockedRequest.getSecurityContext());
    }

    @Test
    public void testFilterValidateInvalidTokenForSaml() throws URISyntaxException {
        UriRoutingContext mockedUriRoutingContext = mock(UriRoutingContext.class);
        URI mockedUri = new URI("/auth/saml/idp/redirect/singlelogout");
        when(mockedUriRoutingContext.getRequestUri()).thenReturn(mockedUri);
        when(mockedUriRoutingContext.getBaseUri()).thenReturn(mockedUri);
        when(mockedRequest.getUriInfo()).thenReturn(mockedUriRoutingContext);

        Date lastAccessed = DateTime.now().minusDays(1).toDate();
        Token token = Token.builder().accessToken("ksadhjfvbladsflsdbf").clientId("2").grantType("client_credentials").tokenExpiryType("InactivityTimeout").tokenTtl( 3600)
                .tokenGeneratedUtc(new Date()).tokenLastAccessUtc(lastAccessed).build();
        when(oAuthProvider.getToken("Bearer TestToken", "/auth/saml/idp/redirect/singlelogout")).thenReturn(token);
        authenticationFilter.filter(mockedRequest);
        assertNotNull(mockedRequest);
        assertNull(mockedRequest.getSecurityContext());

    }

}
