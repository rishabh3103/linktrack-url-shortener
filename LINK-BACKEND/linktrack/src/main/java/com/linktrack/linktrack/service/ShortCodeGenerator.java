package com.linktrack.linktrack.service;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Generates collision-resistant Base62 short codes using a cryptographically strong PRNG.
 */
@Component
public class ShortCodeGenerator {

    private static final String BASE62_ALPHABET =
            "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private static final int DEFAULT_LENGTH = 7;

    private final SecureRandom secureRandom = new SecureRandom();

    public String generateCode() {
        return generateCode(DEFAULT_LENGTH);
    }

    public String generateCode(int length) {
        StringBuilder builder = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            int index = secureRandom.nextInt(BASE62_ALPHABET.length());
            builder.append(BASE62_ALPHABET.charAt(index));
        }
        return builder.toString();
    }
}
