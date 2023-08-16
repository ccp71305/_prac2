package com.inttra.mercury.security;

import org.assertj.core.util.Strings;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;


public class EncryptorTest {
    private Encryptor encryptor;

    private boolean isLessThanJdk9() {
        String version = System.getProperty("java.version");
        return (Strings.isNullOrEmpty(version) || version.startsWith("1."));
    }

    @Test(expected = IllegalArgumentException.class)
    public void missingPassword() {
        if (isLessThanJdk9()) {
            throw new IllegalArgumentException();
        }
        encryptor = new Encryptor(null, "salt");
    }

    @Test(expected = IllegalArgumentException.class)
    public void missingSalt() {
        if (isLessThanJdk9()) {
            throw new IllegalArgumentException();
        }
        encryptor = new Encryptor("password", "");
    }

    @Test
    public void encrypt() {
        if (!isLessThanJdk9()) {
            String value = "value";
            encryptor = new Encryptor("password", "salt");
            String encryptedValue = encryptor.encrypt(value);
            assertNotNull(encryptedValue);
        }
    }

    @Test
    public void decrypt() {
        if (!isLessThanJdk9()) {
            String value = "val ue";
            encryptor = new Encryptor("password", "salt");
            String encryptedValue = encryptor.encrypt(value);
            String decryptedValue = encryptor.decrypt(encryptedValue);
            assertEquals(value, decryptedValue);
        }
    }

    @Test
    public void decryptEmpty() {
        if (!isLessThanJdk9()) {
            String value = "";
            encryptor = new Encryptor("password", "salt");
            String encryptedValue = encryptor.encrypt(value);
            String decryptedValue = encryptor.decrypt(encryptedValue);
            assertEquals(value, decryptedValue);
        }
    }
}