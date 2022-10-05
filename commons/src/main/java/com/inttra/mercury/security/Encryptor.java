package com.inttra.mercury.security;

import com.google.common.base.Strings;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.binary.Hex;
import org.springframework.security.crypto.encrypt.Encryptors;
import org.springframework.security.crypto.encrypt.TextEncryptor;

/**
 * Encrypt/decrypt value using AES/CBC/PKCS5Padding encryption
 */
@Slf4j
public class Encryptor {
    private final TextEncryptor textEncryptor;

    public Encryptor(String password, String salt) {
        if (Strings.isNullOrEmpty(password) || Strings.isNullOrEmpty(salt)) {
            throw new IllegalArgumentException("Missing required value for password and/or salt");
        }
        // Salt must have even number of characters
        if (salt.length() % 2 != 0) {
            salt = salt + "x";
        }
        String saltHex = Hex.encodeHexString(salt.getBytes());
        textEncryptor = Encryptors.text(password, saltHex);
    }

    /**
     * Encrypt value using AES/CBC/PKCS5Padding encryption
     * @param value Raw value to encrypted
     * @return Encrypted value
     */
    public String encrypt(String value)  {
        return textEncryptor.encrypt(value);
    }

    /**
     * Decrypt input value into original raw string, using AES/CBC/PKCS5Padding encryption
     *
     * @param input Encrypted value
     * @return Original raw value
     */
    public String decrypt(String input) {
        return textEncryptor.decrypt(input);
    }

}
