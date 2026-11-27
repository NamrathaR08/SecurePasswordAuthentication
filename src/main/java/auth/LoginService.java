package auth;

import database.UserRepository;
import model.User;
import security.PasswordHasher;
import java.sql.SQLException;
import java.util.Arrays;

public class LoginService {
    public enum Status { SUCCESS, INVALID_CREDENTIALS, LOCKED }
    public record Result(Status status,long retryAfterMillis){}
    private final UserRepository repository;
    private final LoginAttemptManager attempts;
    public LoginService(UserRepository repository,LoginAttemptManager attempts){this.repository=repository;this.attempts=attempts;}

    public Result login(String username,char[] password)throws SQLException{
        try{
            User user=repository.findByUsername(username);
            if(user==null)return new Result(Status.INVALID_CREDENTIALS,0);
            if(attempts.isLocked(user))return new Result(Status.LOCKED,attempts.remainingLockMillis(user));
            boolean valid=PasswordHasher.verify(password,user.getSalt(),user.getPasswordHash(),user.getIterations());
            if(valid){attempts.recordSuccess(user);return new Result(Status.SUCCESS,0);}
            attempts.recordFailure(user);
            User updated=repository.findByUsername(username);
            if(updated!=null&&attempts.isLocked(updated))
                return new Result(Status.LOCKED,attempts.remainingLockMillis(updated));
            return new Result(Status.INVALID_CREDENTIALS,0);
        }finally{if(password!=null)Arrays.fill(password,'\0');}
    }
}
