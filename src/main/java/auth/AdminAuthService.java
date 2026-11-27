package auth;

import java.sql.SQLException;
import java.util.Arrays;

import database.AdminRepository;
import security.PasswordHasher;

public class AdminAuthService {
    private static final int MAX_ADMIN_ATTEMPTS = 3;
    private static final long ADMIN_LOCK_MILLIS = 60_000L;

    private final AdminRepository adminRepository;
    private int failedAttempts = 0;
    private long lockedUntil = 0L;

    public AdminAuthService(AdminRepository adminRepository) {
        this.adminRepository = adminRepository;
    }

    public boolean isLocked() {
        return System.currentTimeMillis() < lockedUntil;
    }

    public long getRemainingLockSeconds() {
        long rem = lockedUntil - System.currentTimeMillis();
        return rem > 0 ? (rem + 999) / 1000 : 0;
    }

    public boolean verifySecretKey(char[] enteredKey) throws SQLException {
        try {
            if (enteredKey == null || enteredKey.length == 0) {
                return false;
            }
            if (isLocked()) {
                return false;
            }

            AdminRepository.AdminCredentialRecord record = adminRepository.getAdminCredential();
            if (record == null) {
                throw new IllegalStateException("Administrator credential is not initialized in database.");
            }

            boolean valid = PasswordHasher.verify(
                enteredKey,
                record.salt(),
                record.hash(),
                record.iterations()
            );

            if (valid) {
                failedAttempts = 0;
                lockedUntil = 0L;
                return true;
            } else {
                failedAttempts++;
                if (failedAttempts >= MAX_ADMIN_ATTEMPTS) {
                    lockedUntil = System.currentTimeMillis() + ADMIN_LOCK_MILLIS;
                }
                return false;
            }
        } finally {
            if (enteredKey != null) {
                Arrays.fill(enteredKey, '\0');
            }
        }
    }
}