package database;

import model.User;
import java.sql.*;

public class UserRepository {
    public boolean usernameExists(String username) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement("SELECT 1 FROM users WHERE username = ?")) {
            p.setString(1, username.trim());
            try (ResultSet r = p.executeQuery()) { return r.next(); }
        }
    }

    public void createUser(String username, byte[] salt, byte[] hash, int iterations) throws SQLException {
        String sql = "INSERT INTO users(username,salt,password_hash,iterations) VALUES(?,?,?,?)";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, username.trim()); p.setBytes(2, salt); p.setBytes(3, hash);
            p.setInt(4, iterations); p.executeUpdate();
        }
    }

    public User findByUsername(String username) throws SQLException {
        String sql = "SELECT user_id,username,salt,password_hash,iterations,failed_attempts,locked_until FROM users WHERE username=?";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, username.trim());
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) return null;
                return new User(r.getLong("user_id"), r.getString("username"), r.getBytes("salt"),
                        r.getBytes("password_hash"), r.getInt("iterations"),
                        r.getInt("failed_attempts"), r.getLong("locked_until"));
            }
        }
    }

    public void resetFailedAttempts(long id) throws SQLException { updateAttempts(id, 0, 0); }
    public void recordFailedAttempt(long id, int count, long until) throws SQLException {
        updateAttempts(id, count, until);
    }
    private void updateAttempts(long id, int count, long until) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement("UPDATE users SET failed_attempts=?, locked_until=? WHERE user_id=?")) {
            p.setInt(1, count); p.setLong(2, until); p.setLong(3, id); p.executeUpdate();
        }
    }
}
