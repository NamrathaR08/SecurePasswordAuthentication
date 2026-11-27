package auth;

import database.UserRepository;
import security.PasswordHasher;
import security.PasswordValidator;
import security.SaltGenerator;
import java.sql.SQLException;
import java.util.Arrays;

public class RegistrationService {
    private final UserRepository repository;
    public RegistrationService(UserRepository repository){this.repository=repository;}

    public void register(String username, char[] password, char[] confirmation) throws SQLException {
        try {
            String error=PasswordValidator.validateForRegistration(username,password);
            if(error!=null) throw new IllegalArgumentException(error);
            if(!Arrays.equals(password,confirmation)) throw new IllegalArgumentException("Passwords do not match.");
            if(repository.usernameExists(username)) throw new IllegalArgumentException("Username is already registered.");
            byte[] salt=SaltGenerator.generateSalt();
            byte[] hash=PasswordHasher.hash(password,salt,PasswordHasher.DEFAULT_ITERATIONS);
            try { repository.createUser(username,salt,hash,PasswordHasher.DEFAULT_ITERATIONS); }
            finally { Arrays.fill(hash,(byte)0); }
        } finally {
            if(password!=null) Arrays.fill(password,'\0');
            if(confirmation!=null) Arrays.fill(confirmation,'\0');
        }
    }
}
