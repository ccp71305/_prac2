package com.inttra.mercury.client;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.extern.slf4j.Slf4j;
import org.glassfish.jersey.client.ClientConfig;
import org.glassfish.jersey.client.ClientProperties;
import org.glassfish.jersey.client.JerseyClientBuilder;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.spec.PKCS8EncodedKeySpec;
import jakarta.ws.rs.client.Client;

import java.util.Arrays;
import java.util.Base64;

import static com.inttra.mercury.util.CommonConstants.CERTIFICATE_BEGIN;
import static com.inttra.mercury.util.CommonConstants.CERTIFICATE_END;
import static com.inttra.mercury.util.CommonConstants.CERTIFICATE_FACTORY_TYPE_X509;
import static com.inttra.mercury.util.CommonConstants.KEYSTORE_TYPE_PKCS12;
import static com.inttra.mercury.util.CommonConstants.KEY_FACTORY_TYPE_RSA;
import static com.inttra.mercury.util.CommonConstants.PRIVATE_KEY_BEGIN;
import static com.inttra.mercury.util.CommonConstants.PRIVATE_KEY_END;
import static com.inttra.mercury.util.CommonConstants.TLS_PROTOCOL;

/**
 * ExternalServiceSSLClient is a specialized HTTP client for secure communication with external services using SSL/TLS.
 * <p>
 * This class builds a Jersey client configured with a PKCS12 keystore containing a provided X.509 certificate and private key.
 * It supports custom connection and read timeouts, and is intended for use cases where mutual TLS authentication is required.
 * <p>
 * Usage:
 * <ul>
 *   <li>Provide PEM-formatted certificate and private key, along with the keystore password.</li>
 *   <li>Configure connection and read timeouts as needed.</li>
 *   <li>Use the client for secure REST API calls to external services.</li>
 * </ul>
 * <p>
 * Thread safety: This class is thread-safe as it only builds and configures the Jersey client during construction.
 */
@Slf4j
public class ExternalServiceSSLClient extends ExternalServiceClient {

    private static final int DEFAULT_CONNECTION_TIMEOUT = 5000; // Default connection timeout in milliseconds
    private static final int DEFAULT_READ_TIMEOUT = 10000; // Default read timeout in milliseconds

    public ExternalServiceSSLClient(String certContent,
                                    String keyContent,
                                    String certPassword,
                                    int connectionTimeout,
                                    int readTimeout) {
        super(ExternalServiceSSLClient.buildJerseyClient(certContent,
                                                         keyContent,
                                                         certPassword,
                                                         connectionTimeout,
                                                         readTimeout));
    }

    /**
     * Build a Jersey client with SSL configuration using the provided certificate and private key.
     *
     * @param certContent    The content of the certificate in PEM format.
     * @param keyContent     The content of the private key in PEM format.
     * @param certPassword   The password for the private key.
     * @return A configured Jersey client.
     */
    private static Client buildJerseyClient(@Valid @NotEmpty String certContent,
                                            @Valid @NotEmpty String keyContent,
                                            @Valid @NotEmpty String certPassword,
                                            int connectionTimeout,
                                            int readTimeout) {
        try {

            // Load the key and certificate into a KeyStore
            KeyStore keyStore = buildKeyStore(certContent, keyContent, certPassword);

            // Create SSLContext
            SSLContext sslContext = buildSSLContext(keyStore, certPassword);

            // Set connection, read, and socket timeouts
            ClientConfig clientConfig = new ClientConfig();
            clientConfig.property(ClientProperties.CONNECT_TIMEOUT, connectionTimeout > 0 ? connectionTimeout : DEFAULT_CONNECTION_TIMEOUT);
            clientConfig.property(ClientProperties.READ_TIMEOUT, readTimeout > 0 ? readTimeout : DEFAULT_READ_TIMEOUT);

            // Create and return Jersey client
            return JerseyClientBuilder.newBuilder()
                    .withConfig(clientConfig)
                    .sslContext(sslContext)
                    .build();
        } catch (Exception e) {
            log.error("Error while building Jersey client with SSL configuration", e);
            throw new RuntimeException("Failed to build Jersey client", e);
        }
    }

    /**
     * Creates a PKCS12 KeyStore containing the provided certificate and private key.
     *
     * @param certificate the X509 certificate
     * @param privateKey the private key
     * @param certPassword the password for the keystore
     * @return a KeyStore instance containing the certificate and private key
     * @throws Exception if the keystore cannot be created
     */
    private static KeyStore buildKeyStore(String certContent, String keyContent, String certPassword) throws Exception {
        // Parse the private key

        byte[] privateKeyBytes = cleanAndDecodeCertificateKey(keyContent);
        PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(privateKeyBytes);
        PrivateKey privateKey = KeyFactory.getInstance(KEY_FACTORY_TYPE_RSA).generatePrivate(keySpec);

        // Parse the certificate
        byte[] certBytes = cleanAndDecodeCertificateKey(certContent);
        CertificateFactory certFactory = CertificateFactory.getInstance(CERTIFICATE_FACTORY_TYPE_X509);
        Certificate certificate = certFactory.generateCertificate(new ByteArrayInputStream(certBytes));

        // Load the key and certificate into a KeyStore
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE_TYPE_PKCS12);
        keyStore.load(null, certPassword.toCharArray());
        // Store the private key and certificate in the keystore under the alias "alias"
        keyStore.setKeyEntry("alias", privateKey, certPassword.toCharArray(), new Certificate[]{certificate});

        return keyStore;
    }

    /**
     * Builds an SSLContext using the provided KeyStore and password.
     *
     * @param keyStore the KeyStore containing certificate and private key
     * @param certPassword the password for the keystore
     * @return an initialized SSLContext
     * @throws Exception if SSLContext cannot be created
     */
    private static SSLContext buildSSLContext(KeyStore keyStore, String certPassword) throws Exception {
        // Initialize KeyManagerFactory with the keystore and password
        KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        kmf.init(keyStore, certPassword.toCharArray());

        // Initialize TrustManagerFactory with the NULL keystore, which uses the JVM's default truststore
        // This is suitable for most cases where the server's certificate is trusted by the JVM
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init((KeyStore)null); // <-- This uses the JVM's default truststore

        // Create and initialize SSLContext with key and trust managers
        SSLContext sslContext = SSLContext.getInstance(TLS_PROTOCOL);
        sslContext.init(kmf.getKeyManagers(), tmf.getTrustManagers(), null);

        return sslContext;
    }

    /**
     * Cleans PEM content by removing headers, footers, and whitespace, then decodes the result as Base64.
     * This method works for both certificates and private keys in PEM format.
     *
     * @param content the PEM content as a string
     * @return the decoded byte array, or an empty array if input is null or empty
     */
    private static byte[] cleanAndDecodeCertificateKey(String content) {
        if (content == null || content.isEmpty()) {
            return new byte[0];
        }
        // Remove PEM headers, footers, and all whitespace
        String cleanedContent = content.replace(CERTIFICATE_BEGIN, "")
                                       .replace(CERTIFICATE_END, "")
                                       .replace(PRIVATE_KEY_BEGIN, "")
                                       .replace(PRIVATE_KEY_END, "")
                                       .replaceAll("\\s", "");
        // Decode the cleaned Base64 content
        return Base64.getDecoder().decode(cleanedContent);
    }
}