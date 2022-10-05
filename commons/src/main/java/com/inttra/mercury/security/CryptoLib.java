package com.inttra.mercury.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Slf4j
public class CryptoLib {
    private static final int DEFAULT_LOG_ROUNDS = 10;

    private BCryptPasswordEncoder bCryptPasswordEncoder;

    public CryptoLib(int logRounds) {
        this.bCryptPasswordEncoder = new BCryptPasswordEncoder(logRounds);
    }

    public CryptoLib() {
        this.bCryptPasswordEncoder = new BCryptPasswordEncoder(DEFAULT_LOG_ROUNDS);
    }

    public String hash(String password) {
        return bCryptPasswordEncoder.encode(password);
    }

    public boolean verifyHash(String password, String hash) {
        return bCryptPasswordEncoder.matches(password, hash);
    }
}
