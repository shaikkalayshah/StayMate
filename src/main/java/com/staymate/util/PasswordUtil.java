package com.staymate.util;

import java.security.*;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class PasswordUtil {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int ITERATIONS = 600_000;
    private PasswordUtil() {}

    public static String randomToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static byte[] digest(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(UTF_8));
        } catch (GeneralSecurityException e) { throw new IllegalStateException(e); }
    }

    private static byte[] derive(String password, String salt) {
        var spec = new PBEKeySpec(password.toCharArray(), salt.getBytes(UTF_8), ITERATIONS, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) { throw new IllegalStateException(e); }
        finally { spec.clearPassword(); }
    }

    public static String hash(String password) {
        String salt = randomToken();
        return "pbkdf2-sha256:" + ITERATIONS + ":" + salt + ":" +
                Base64.getEncoder().encodeToString(derive(password, salt));
    }

    public static boolean matches(String password, String stored) {
        String[] fields = stored.split(":");
        if (fields.length != 4 || !fields[0].equals("pbkdf2-sha256") ||
                !fields[1].equals(Integer.toString(ITERATIONS))) {
            derive(password, "missing-account-timing-pad");
            return false;
        }
        try {
            return MessageDigest.isEqual(derive(password, fields[2]), Base64.getDecoder().decode(fields[3]));
        } catch (IllegalArgumentException invalid) { return false; }
    }
}
