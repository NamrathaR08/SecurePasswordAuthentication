package security;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Arrays;

public final class PasswordHasher {
    public static final int DEFAULT_ITERATIONS = 600_000;
    public static final int KEY_LENGTH_BITS = 256;
    private PasswordHasher() {}

    public static byte[] hash(char[] password, byte[] salt, int iterations) {
        if (password == null || salt == null || iterations < 1)
            throw new IllegalArgumentException("Invalid password hashing input.");
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, KEY_LENGTH_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return factory.generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2-HMAC-SHA-256 unavailable.", e);
        } finally { spec.clearPassword(); }
    }

    public static boolean verify(char[] password, byte[] salt, byte[] expected, int iterations) {
        byte[] actual = hash(password, salt, iterations);
        try { return MessageDigest.isEqual(actual, expected); }
        finally { Arrays.fill(actual, (byte) 0); }
    }
}
