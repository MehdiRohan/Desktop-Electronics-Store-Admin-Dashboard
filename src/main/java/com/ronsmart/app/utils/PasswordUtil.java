package com.ronsmart.app.utils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Salted SHA-256 password hashing utility with backward-compatible verification
 * for legacy plain-text rows in existing databases.
 */
public final class PasswordUtil {

    private static final String PREFIX = "sha256:";
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtil() {}

    public static String hash(String rawPassword) {
        byte[] saltBytes = new byte[8];
        RANDOM.nextBytes(saltBytes);
        String salt = HexFormat.of().formatHex(saltBytes);
        String digest = sha256Hex(salt + ":" + rawPassword);
        return PREFIX + salt + ":" + digest;
    }

    public static boolean verify(String rawPassword, String storedPassword) {
        if (rawPassword == null || storedPassword == null) {
            return false;
        }
        if (!storedPassword.startsWith(PREFIX)) {
            return rawPassword.equals(storedPassword);
        }
        String remainder = storedPassword.substring(PREFIX.length());
        int split = remainder.indexOf(':');
        if (split <= 0) {
            return false;
        }
        String salt = remainder.substring(0, split);
        String expectedHash = remainder.substring(split + 1);
        String actualHash = sha256Hex(salt + ":" + rawPassword);
        return MessageDigest.isEqual(
                expectedHash.getBytes(StandardCharsets.UTF_8),
                actualHash.getBytes(StandardCharsets.UTF_8)
        );
    }

    public static boolean needsRehash(String storedPassword) {
        return storedPassword != null && !storedPassword.startsWith(PREFIX);
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
