package security;

import java.security.SecureRandom;

public final class SaltGenerator {
    private static final SecureRandom RANDOM = new SecureRandom();
    public static final int SALT_LENGTH_BYTES = 16;
    private SaltGenerator() {}
    public static byte[] generateSalt() {
        byte[] salt = new byte[SALT_LENGTH_BYTES];
        RANDOM.nextBytes(salt);
        return salt;
    }
}
