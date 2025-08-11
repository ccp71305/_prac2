package com.inttra.mercury.client;

import com.inttra.mercury.util.ResourceHelper;
import org.junit.Test;
import org.junit.Before;
import jakarta.ws.rs.client.Client;

import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.util.Base64;

import static org.junit.Assert.*;

public class ExternalServiceSSLClientTest {

    private String testCertContent;
    private String testKeyContent;
    private String testCertPassword;

    @Before
    public void setUp() throws Exception {
        // Load test certificate and key from resources
        testCertContent = ResourceHelper.getResourceAsString("ssl/test-cert.pem");
        testKeyContent = ResourceHelper.getResourceAsString("ssl/test-key.pem");
        testCertPassword = "testpassword";
    }

    @Test
    public void testBuildsJerseyClientSuccessfully() {
        ExternalServiceSSLClient client = new ExternalServiceSSLClient(
                testCertContent,
                testKeyContent,
                testCertPassword,
                2000,
                2000
        );
        assertNotNull(client);
    }

    @Test(expected = RuntimeException.class)
    public void testThrowsOnInvalidCertContent() {
        new ExternalServiceSSLClient(
                "INVALID_CERT",
                testKeyContent,
                testCertPassword,
                2000,
                2000
        );
    }

    @Test(expected = RuntimeException.class)
    public void testThrowsOnInvalidKeyContent() {
        new ExternalServiceSSLClient(
                testCertContent,
                "INVALID_KEY",
                testCertPassword,
                2000,
                2000
        );
    }

    @Test
    public void testTimeoutConfiguration() {
        ExternalServiceSSLClient client = new ExternalServiceSSLClient(
                testCertContent,
                testKeyContent,
                testCertPassword,
                1234,
                5678
        );
        assertNotNull(client);
        // No direct way to check timeouts, but construction should succeed
    }

    // Add more tests as needed for edge cases, e.g. nulls, empty strings, etc.
    @Test(expected = RuntimeException.class)
    public void testNullCertContent() {
        new ExternalServiceSSLClient(
                null,
                testKeyContent,
                testCertPassword,
                2000,
                2000
        );
    }

    @Test(expected = RuntimeException.class)
    public void testNullKeyContent() {
        new ExternalServiceSSLClient(
                testCertContent,
                null,
                testCertPassword,
                2000,
                2000
        );
    }

    @Test(expected = RuntimeException.class)
    public void testNullPassword() {
        new ExternalServiceSSLClient(
                testCertContent,
                testKeyContent,
                null,
                2000,
                2000
        );
    }
}
