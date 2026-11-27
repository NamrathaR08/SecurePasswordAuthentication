package database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import model.VaultEntry;

public class VaultRepository {

    public record VaultConfig(long userId, byte[] vaultSalt, int iterations, byte[] verifierIv, byte[] verifierCiphertext) {}

    public VaultConfig getVaultConfig(long userId) throws SQLException {
        String sql = "SELECT user_id, vault_salt, iterations, verifier_iv, verifier_ciphertext FROM dbo.UserVaultConfig WHERE user_id = ?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setLong(1, userId);
            try (ResultSet rs = p.executeQuery()) {
                if (!rs.next()) return null;
                return new VaultConfig(
                    rs.getLong("user_id"),
                    rs.getBytes("vault_salt"),
                    rs.getInt("iterations"),
                    rs.getBytes("verifier_iv"),
                    rs.getBytes("verifier_ciphertext")
                );
            }
        }
    }

    public void saveVaultConfig(long userId, byte[] vaultSalt, int iterations, byte[] verifierIv, byte[] verifierCiphertext) throws SQLException {
        String sql =
            "INSERT INTO dbo.UserVaultConfig (user_id, vault_salt, iterations, verifier_iv, verifier_ciphertext) " +
            "VALUES (?, ?, ?, ?, ?)";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setLong(1, userId);
            p.setBytes(2, vaultSalt);
            p.setInt(3, iterations);
            p.setBytes(4, verifierIv);
            p.setBytes(5, verifierCiphertext);
            p.executeUpdate();
        }
    }

    public List<VaultEntry> findEntriesByUserId(long userId) throws SQLException {
        String sql =
            "SELECT entry_id, user_id, site_name, site_url, login_username, iv, ciphertext, notes, updated_at " +
            "FROM dbo.VaultEntries WHERE user_id = ? ORDER BY site_name ASC";
        List<VaultEntry> entries = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setLong(1, userId);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) {
                    entries.add(new VaultEntry(
                        rs.getLong("entry_id"),
                        rs.getLong("user_id"),
                        rs.getString("site_name"),
                        rs.getString("site_url"),
                        rs.getString("login_username"),
                        rs.getBytes("iv"),
                        rs.getBytes("ciphertext"),
                        rs.getString("notes"),
                        rs.getTimestamp("updated_at")
                    ));
                }
            }
        }
        return entries;
    }

    public void addEntry(long userId, String siteName, String siteUrl, String loginUsername, byte[] iv, byte[] ciphertext, String notes) throws SQLException {
        String sql =
            "INSERT INTO dbo.VaultEntries (user_id, site_name, site_url, login_username, iv, ciphertext, notes) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setLong(1, userId);
            p.setString(2, siteName);
            p.setString(3, siteUrl);
            p.setString(4, loginUsername);
            p.setBytes(5, iv);
            p.setBytes(6, ciphertext);
            p.setString(7, notes);
            p.executeUpdate();
        }
    }

    public void updateEntry(long entryId, long userId, String siteName, String siteUrl, String loginUsername, byte[] iv, byte[] ciphertext, String notes) throws SQLException {
        String sql =
            "UPDATE dbo.VaultEntries " +
            "SET site_name = ?, site_url = ?, login_username = ?, iv = ?, ciphertext = ?, notes = ?, updated_at = GETDATE() " +
            "WHERE entry_id = ? AND user_id = ?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, siteName);
            p.setString(2, siteUrl);
            p.setString(3, loginUsername);
            p.setBytes(4, iv);
            p.setBytes(5, ciphertext);
            p.setString(6, notes);
            p.setLong(7, entryId);
            p.setLong(8, userId);
            p.executeUpdate();
        }
    }

    public void deleteEntry(long entryId, long userId) throws SQLException {
        String sql = "DELETE FROM dbo.VaultEntries WHERE entry_id = ? AND user_id = ?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setLong(1, entryId);
            p.setLong(2, userId);
            p.executeUpdate();
        }
    }
}