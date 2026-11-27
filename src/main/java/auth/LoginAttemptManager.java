package auth;

import database.UserRepository;
import model.User;
import java.sql.SQLException;

public class LoginAttemptManager {
    public static final int MAX_ATTEMPTS=5;
    public static final long LOCK_DURATION_MILLIS=60_000L;
    private final UserRepository repository;
    public LoginAttemptManager(UserRepository repository){this.repository=repository;}
    public boolean isLocked(User user){return user.getLockedUntil()>System.currentTimeMillis();}
    public long remainingLockMillis(User user){return Math.max(0,user.getLockedUntil()-System.currentTimeMillis());}
    public void recordFailure(User user)throws SQLException{
        int count=user.getFailedAttempts()+1;
        long until=count>=MAX_ATTEMPTS?System.currentTimeMillis()+LOCK_DURATION_MILLIS:0L;
        repository.recordFailedAttempt(user.getUserId(),count,until);
    }
    public void recordSuccess(User user)throws SQLException{repository.resetFailedAttempts(user.getUserId());}
}
