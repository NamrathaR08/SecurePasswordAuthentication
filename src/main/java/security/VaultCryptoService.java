package security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class VaultCryptoService {
    public static final int GCM_IV_LENGTH_BYTES = 12;
    public static final int GCM_TAG_LENGTH_BITS = 128;
    public static final String VERIFIER_PLAINTEXT = "SECURE_VAULT_VERIFIER_V1";
    private static final SecureRandom RANDOM = new SecureRandom();

    private VaultCryptoService() {}

    public record EncryptedPayload(byte[] iv, byte[] ciphertext) {}

    public static SecretKey deriveVaultKey(char[] masterPassword, byte[] vaultSalt, int iterations) {
        byte[] rawKey = PasswordHasher.hash(masterPassword, vaultSalt, iterations);
        try {
            return new SecretKeySpec(rawKey, "AES");
        } finally {
            Arrays.fill(rawKey, (byte) 0);
        }
    }

    public static EncryptedPayload encryptString(String plaintext, SecretKey key) {
        if (plaintext == null) {
            throw new IllegalArgumentException("Plaintext cannot be null.");
        }
        byte[] plainBytes = plaintext.getBytes(StandardCharsets.UTF_8);
        try {
            return encryptBytes(plainBytes, key);
        } finally {
            Arrays.fill(plainBytes, (byte) 0);
        }
    }

    public static EncryptedPayload encryptChars(char[] plaintext, SecretKey key) {
        if (plaintext == null) {
            throw new IllegalArgumentException("Plaintext cannot be null.");
        }
        byte[] plainBytes = new String(plaintext).getBytes(StandardCharsets.UTF_8);
        try {
            return encryptBytes(plainBytes, key);
        } finally {
            Arrays.fill(plainBytes, (byte) 0);
        }
    }

    public static EncryptedPayload encryptBytes(byte[] plainBytes, SecretKey key) {
        try {
            byte[] iv = new byte[GCM_IV_LENGTH_BYTES];
            RANDOM.nextBytes(iv);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            byte[] ciphertext = cipher.doFinal(plainBytes);

            return new EncryptedPayload(iv, ciphertext);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("AES-256-GCM encryption failed.", e);
        }
    }

    public static String decryptToString(byte[] iv, byte[] ciphertext, SecretKey key) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
        byte[] plainBytes = cipher.doFinal(ciphertext);
        try {
            return new String(plainBytes, StandardCharsets.UTF_8);
        } finally {
            Arrays.fill(plainBytes, (byte) 0);
        }
    }

    public static boolean verifyVaultKey(byte[] verifierIv, byte[] verifierCiphertext, SecretKey candidateKey) {
        try {
            String decrypted = decryptToString(verifierIv, verifierCiphertext, candidateKey);
            return VERIFIER_PLAINTEXT.equals(decrypted);
        } catch (GeneralSecurityException e) {
            return false;
        }
    }

    public static String generateStrongPassword(int length) {
        final String upper = "ABCDEFGHJKLMNPQRSTUVWXYZ";
        final String lower = "abcdefghijkmnopqrstuvwxyz";
        final String digits = "23456789";
        final String symbols = "!@#$%^&*()-_=+[]{}";
        final String all = upper + lower + digits + symbols;

        int targetLen = Math.max(12, length);
        char[] pwd = new char[targetLen];
        pwd[0] = upper.charAt(RANDOM.nextInt(upper.length()));
        pwd[1] = lower.charAt(RANDOM.nextInt(lower.length()));
        pwd[2] = digits.charAt(RANDOM.nextInt(digits.length()));
        pwd[3] = symbols.charAt(RANDOM.nextInt(symbols.length()));

        for (int i = 4; i < targetLen; i++) {
            pwd[i] = all.charAt(RANDOM.nextInt(all.length()));
        }
        // Fisher-Yates shuffle
        for (int i = targetLen - 1; i > 0; i--) {
            int j = RANDOM.nextInt(i + 1);
            char tmp = pwd[i];
            pwd[i] = pwd[j];
            pwd[j] = tmp;
        }
        String result = new String(pwd);
        Arrays.fill(pwd, '\0');
        return result;
    }
}