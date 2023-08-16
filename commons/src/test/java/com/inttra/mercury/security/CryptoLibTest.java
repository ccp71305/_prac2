package com.inttra.mercury.security;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertTrue;

public class CryptoLibTest {

    private static CryptoLib cryptoLib;

    @Before
    public void setUp() throws Exception {
        cryptoLib = new CryptoLib(10);
    }

    @Test
    public void verifyHash() throws Exception {
        String hashedPassword = cryptoLib.hash("Password-1");
        System.out.println(hashedPassword);
        assertTrue(cryptoLib.verifyHash("Password-1", hashedPassword));
    }

}