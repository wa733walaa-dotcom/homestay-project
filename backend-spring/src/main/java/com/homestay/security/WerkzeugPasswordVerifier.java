package com.homestay.security;

import org.bouncycastle.crypto.generators.SCrypt;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Locale;

/**
 * Compatible with Flask/Werkzeug {@code check_password_hash} (scrypt / pbkdf2).
 */
public final class WerkzeugPasswordVerifier {

    private static final String SALT_CHARS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    private WerkzeugPasswordVerifier() {
    }

    /** Werkzeug default (scrypt:32768:8:1); used when hashing on register/password change. */
    public static String hashPasswordScryptDefault(String password) {
        SecureRandom r = new SecureRandom();
        StringBuilder sb = new StringBuilder(16);
        for (int i = 0; i < 16; i++) {
            sb.append(SALT_CHARS.charAt(r.nextInt(SALT_CHARS.length())));
        }
        String salt = sb.toString();
        byte[] dk = SCrypt.generate(
                password.getBytes(StandardCharsets.UTF_8),
                salt.getBytes(StandardCharsets.UTF_8),
                32768,
                8,
                1,
                64
        );
        return "scrypt:32768:8:1$" + salt + "$" + toHex(dk);
    }

    public static boolean matches(String password, String pwhash) {
        if (password == null || pwhash == null) {
            return false;
        }
        String[] parts = pwhash.split("\\$", 3);
        if (parts.length != 3) {
            return false;
        }
        String method = parts[0];
        String salt = parts[1];
        String expectedHex = parts[2];
        try {
            String computed = hashInternal(method, salt, password);
            return MessageDigest.isEqual(
                    computed.getBytes(StandardCharsets.UTF_8),
                    expectedHex.getBytes(StandardCharsets.UTF_8)
            );
        } catch (Exception e) {
            return false;
        }
    }

    private static String hashInternal(String methodSpec, String salt, String password)
            throws NoSuchAlgorithmException, InvalidKeySpecException {
        String[] methodParts = methodSpec.split(":");
        String method = methodParts[0].toLowerCase(Locale.ROOT);
        byte[] saltBytes = salt.getBytes(StandardCharsets.UTF_8);
        byte[] passwordBytes = password.getBytes(StandardCharsets.UTF_8);

        if ("scrypt".equals(method)) {
            int n;
            int r;
            int p;
            if (methodParts.length <= 1) {
                n = 32768;
                r = 8;
                p = 1;
            } else {
                if (methodParts.length < 4) {
                    throw new IllegalArgumentException("scrypt params");
                }
                n = Integer.parseInt(methodParts[1]);
                r = Integer.parseInt(methodParts[2]);
                p = Integer.parseInt(methodParts[3]);
            }
            byte[] dk = SCrypt.generate(passwordBytes, saltBytes, n, r, p, 64);
            return toHex(dk);
        }

        if ("pbkdf2".equals(method)) {
            String hashName = "sha256";
            int iterations = 1_000_000;
            if (methodParts.length >= 2) {
                hashName = methodParts[1];
            }
            if (methodParts.length >= 3) {
                iterations = Integer.parseInt(methodParts[2]);
            }
            String alg = "PBKDF2WithHmac" + hashName.replace("-", "").toUpperCase(Locale.ROOT);
            if ("SHA256".equalsIgnoreCase(hashName) || "sha256".equals(hashName)) {
                alg = "PBKDF2WithHmacSHA256";
            } else if ("SHA1".equalsIgnoreCase(hashName)) {
                alg = "PBKDF2WithHmacSHA1";
            }
            int dkBits = "sha512".equalsIgnoreCase(hashName) ? 512 : 256;
            PBEKeySpec spec = new PBEKeySpec(
                    password.toCharArray(),
                    saltBytes,
                    iterations,
                    dkBits
            );
            SecretKeyFactory skf = SecretKeyFactory.getInstance(alg);
            byte[] dk = skf.generateSecret(spec).getEncoded();
            return toHex(dk);
        }

        throw new IllegalArgumentException("Unsupported method: " + methodSpec);
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format(Locale.ROOT, "%02x", b));
        }
        return sb.toString();
    }
}
