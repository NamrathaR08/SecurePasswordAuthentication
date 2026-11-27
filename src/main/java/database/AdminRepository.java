package database;

import model.AdminUserView;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class AdminRepository {

    public record AdminCredentialRecord(byte[] salt, byte[] hash, int iterations) {}

    public AdminCredentialRecord getAdminCredential() throws SQLException {
        String sql = "SELECT secret_salt, secret_hash, iterations FROM dbo.AdminAuthorization WHERE role_name = 'SUPER_ADMIN'";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql);
             ResultSet rs = p.executeQuery()) {
            if (!rs.next()) {
                return null;
            }
            return new AdminCredentialRecord(
                rs.getBytes("secret_salt"),
                rs.getBytes("secret_hash"),
                rs.getInt("iterations")
            );
        }
    }

    /**
     * Normal access level: returns only username, password_hash, salt, and iterations.
     */
    public List<AdminUserView> getNormalUserRecords() throws SQLException {
        String sql = "SELECT username, salt, password_hash, iterations FROM dbo.Users ORDER BY username ASC";
        List<AdminUserView> list = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql);
             ResultSet rs = p.executeQuery()) {
            while (rs.next()) {
                list.add(new AdminUserView(
                    -1L,
                    rs.getString("username"),
                    rs.getBytes("salt"),
                    rs.getBytes("password_hash"),
                    rs.getInt("iterations"),
                    -1,
                    0L,
                    "RESTRICTED",
                    null
                ));
            }
        }
        return list;
    }

    /**
     * Authorized administrator level: returns full permitted account metadata.
     * Note: Original plaintext passwords are never stored and cannot be recovered.
     */
    public List<AdminUserView> getAuthorizedUserRecords() throws SQLException {
        String sql =
            "SELECT user_id, username, salt, password_hash, iterations, " +
            "failed_attempts, locked_until, account_status, created_at " +
            "FROM dbo.Users ORDER BY user_id ASC";
        List<AdminUserView> list = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql);
             ResultSet rs = p.executeQuery()) {
            while (rs.next()) {
                list.add(new AdminUserView(
                    rs.getLong("user_id"),
                    rs.getString("username"),
                    rs.getBytes("salt"),
                    rs.getBytes("password_hash"),
                    rs.getInt("iterations"),
                    rs.getInt("failed_attempts"),
                    rs.getLong("locked_until"),
                    rs.getString("account_status"),
                    rs.getTimestamp("created_at")
                ));
            }
        }
        return list;
    }

    public void updateAccountStatus(long userId, String newStatus) throws SQLException {
        if (!"ACTIVE".equals(newStatus) && !"SUSPENDED".equals(newStatus)) {
            throw new IllegalArgumentException("Invalid account status.");
        }
        String sql = "UPDATE dbo.Users SET account_status = ? WHERE user_id = ?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, newStatus);
            p.setLong(2, userId);
            p.executeUpdate();
        }
    }
}