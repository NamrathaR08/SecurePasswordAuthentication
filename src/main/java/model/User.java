package model;

public class User {
    private final long userId;
    private final String username;
    private final byte[] salt, passwordHash;
    private final int iterations, failedAttempts;
    private final long lockedUntil;

    public User(long id, String username, byte[] salt, byte[] hash, int iterations, int attempts, long lockedUntil) {
        this.userId=id; this.username=username; this.salt=salt.clone(); this.passwordHash=hash.clone();
        this.iterations=iterations; this.failedAttempts=attempts; this.lockedUntil=lockedUntil;
    }
    public long getUserId(){return userId;}
    public String getUsername(){return username;}
    public byte[] getSalt(){return salt.clone();}
    public byte[] getPasswordHash(){return passwordHash.clone();}
    public int getIterations(){return iterations;}
    public int getFailedAttempts(){return failedAttempts;}
    public long getLockedUntil(){return lockedUntil;}
}
