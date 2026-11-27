package model;

import java.sql.Timestamp;

public class AdminUserView {
    private final long userId;
    private final String username;
    private final byte[] salt;
    private final byte[] passwordHash;
    private final int iterations;
    private final int failedAttempts;
    private final long lockedUntil;
    private final String accountStatus;
    private final Timestamp createdAt;

    public AdminUserView(
            long userId,
            String username,
            byte[] salt,
            byte[] passwordHash,
            int iterations,
            int failedAttempts,
            long lockedUntil,
            String accountStatus,
            Timestamp createdAt) {
        this.userId = userId;
        this.username = username;
        this.salt = salt != null ? salt.clone() : new byte[0];
        this.passwordHash = passwordHash != null ? passwordHash.clone() : new byte[0];
        this.iterations = iterations;
        this.failedAttempts = failedAttempts;
        this.lockedUntil = lockedUntil;
        this.accountStatus = accountStatus;
        this.createdAt = createdAt;
    }

    public long getUserId() { return userId; }
    public String getUsername() { return username; }
    public byte[] getSalt() { return salt.clone(); }
    public byte[] getPasswordHash() { return passwordHash.clone(); }
    public int getIterations() { return iterations; }
    public int getFailedAttempts() { return failedAttempts; }
    public long getLockedUntil() { return lockedUntil; }
    public String getAccountStatus() { return accountStatus; }
    public Timestamp getCreatedAt() { return createdAt; }
}