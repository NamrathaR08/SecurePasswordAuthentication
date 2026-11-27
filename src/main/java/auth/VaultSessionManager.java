package auth;

import java.security.GeneralSecurityException;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

import javax.crypto.SecretKey;
import javax.security.auth.DestroyFailedException;

import database.VaultRepository;
import model.VaultEntry;
import security.PasswordHasher;
import security.PasswordValidator;
import security.SaltGenerator;
import security.VaultCryptoService;

public class VaultSessionManager {
    public static final long AUTO_LOCK_MILLIS = 120_000L; // 2 minutes inactivity auto-lock

    private final VaultRepository vaultRepository;
    private final long userId;
    private SecretKey activeVaultKey;
    private long lastActivityMillis;

    public VaultSessionManager(VaultRepository vaultRepository, long userId) {
        this.vaultRepository = vaultRepository;
        this.userId = userId;
    }

    public boolean isVaultConfigured() throws SQLException {
        return vaultRepository.getVaultConfig(userId) != null;
    }

    public synchronized boolean isUnlocked() {
        if (activeVaultKey == null) return false;
        if (System.currentTimeMillis() - lastActivityMillis > AUTO_LOCK_MILLIS) {
            lock();
            return false;
        }
        return true;
    }

    public synchronized void touchActivity() {
        if (activeVaultKey != null) {
            lastActivityMillis = System.currentTimeMillis();
        }
    }

    public synchronized void setupMasterPassword(char[] masterPassword, char[] confirmation) throws SQLException {
        try {
            if (masterPassword == null || masterPassword.length < 10) {
                throw new IllegalArgumentException("Master Password must be at least 10 characters long.");
            }
            if (PasswordValidator.strength(masterPassword) == PasswordValidator.Strength.WEAK) {
                throw new IllegalArgumentException("Master Password is too weak. Mix uppercase, lowercase, digits, and symbols.");
            }
            if (!Arrays.equals(masterPassword, confirmation)) {
                throw new IllegalArgumentException("Master Passwords do not match.");
            }
            if (isVaultConfigured()) {
                throw new IllegalStateException("Vault is already initialized for this user.");
            }

            byte[] vaultSalt = SaltGenerator.generateSalt();
            int iterations = PasswordHasher.DEFAULT_ITERATIONS;
            SecretKey key = VaultCryptoService.deriveVaultKey(masterPassword, vaultSalt, iterations);

            VaultCryptoService.EncryptedPayload verifier =
                VaultCryptoService.encryptString(VaultCryptoService.VERIFIER_PLAINTEXT, key);

            vaultRepository.saveVaultConfig(userId, vaultSalt, iterations, verifier.iv(), verifier.ciphertext());

            this.activeVaultKey = key;
            this.lastActivityMillis = System.currentTimeMillis();
        } finally {
            if (masterPassword != null) Arrays.fill(masterPassword, '\0');
            if (confirmation != null) Arrays.fill(confirmation, '\0');
        }
    }

    public synchronized boolean unlock(char[] masterPassword) throws SQLException {
        try {
            VaultRepository.VaultConfig config = vaultRepository.getVaultConfig(userId);
            if (config == null) {
                throw new IllegalStateException("Vault is not configured yet.");
            }
            SecretKey candidate = VaultCryptoService.deriveVaultKey(masterPassword, config.vaultSalt(), config.iterations());
            boolean valid = VaultCryptoService.verifyVaultKey(config.verifierIv(), config.verifierCiphertext(), candidate);
            if (valid) {
                this.activeVaultKey = candidate;
                this.lastActivityMillis = System.currentTimeMillis();
                return true;
            } else {
                destroyKey(candidate);
                return false;
            }
        } finally {
            if (masterPassword != null) Arrays.fill(masterPassword, '\0');
        }
    }

    public synchronized void lock() {
        if (activeVaultKey != null) {
            destroyKey(activeVaultKey);
            activeVaultKey = null;
        }
    }

    private void destroyKey(SecretKey key) {
        try {
            if (!key.isDestroyed()) {
                key.destroy();
            }
        } catch (DestroyFailedException ignored) {
            // SecretKeySpec in standard JDK does not implement Destroyable; reference is cleared
        }
    }

    public synchronized List<VaultEntry> loadEntries() throws SQLException {
        ensureUnlocked();
        return vaultRepository.findEntriesByUserId(userId);
    }

    public synchronized String decryptEntryPassword(VaultEntry entry) throws GeneralSecurityException {
        ensureUnlocked();
        return VaultCryptoService.decryptToString(entry.getIv(), entry.getCiphertext(), activeVaultKey);
    }

    public synchronized void addEntry(String siteName, String siteUrl, String loginUsername, char[] sitePassword, String notes) throws SQLException {
        ensureUnlocked();
        try {
            VaultCryptoService.EncryptedPayload encrypted = VaultCryptoService.encryptChars(sitePassword, activeVaultKey);
            vaultRepository.addEntry(userId, siteName, siteUrl, loginUsername, encrypted.iv(), encrypted.ciphertext(), notes);
        } finally {
            if (sitePassword != null) Arrays.fill(sitePassword, '\0');
        }
    }

    public synchronized void updateEntry(long entryId, String siteName, String siteUrl, String loginUsername, char[] sitePassword, String notes) throws SQLException {
        ensureUnlocked();
        try {
            VaultCryptoService.EncryptedPayload encrypted = VaultCryptoService.encryptChars(sitePassword, activeVaultKey);
            vaultRepository.updateEntry(entryId, userId, siteName, siteUrl, loginUsername, encrypted.iv(), encrypted.ciphertext(), notes);
        } finally {
            if (sitePassword != null) Arrays.fill(sitePassword, '\0');
        }
    }

    public synchronized void deleteEntry(long entryId) throws SQLException {
        ensureUnlocked();
        vaultRepository.deleteEntry(entryId, userId);
    }

    private void ensureUnlocked() {
        if (!isUnlocked()) {
            throw new IllegalStateException("Vault is locked. Please unlock with your Master Password.");
        }
        touchActivity();
    }
}