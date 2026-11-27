package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;

import security.PasswordHasher;
import security.SaltGenerator;

public class DatabaseConnection {

    private static final String URL =
        "jdbc:sqlserver://localhost:14330;"
        + "databaseName=SecurePasswordDB;"
        + "encrypt=true;"
        + "trustServerCertificate=true;";

    private static final String USER =
        System.getenv("SQLSERVER_USER");

    private static final String PASSWORD =
        System.getenv("SQLSERVER_PASSWORD");

    public static Connection getConnection() throws SQLException {
        if (USER == null || PASSWORD == null) {
            throw new SQLException(
                "SQL Server username or password is not configured."
            );
        }
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static void initializeDatabase() {
        String createUsersTable =
            "IF OBJECT_ID('dbo.Users', 'U') IS NULL " +
            "CREATE TABLE dbo.Users (" +
            "user_id INT IDENTITY(1,1) PRIMARY KEY, " +
            "username VARCHAR(100) NOT NULL UNIQUE, " +
            "salt VARBINARY(32) NOT NULL, " +
            "password_hash VARBINARY(64) NOT NULL, " +
            "iterations INT NOT NULL DEFAULT 600000, " +
            "failed_attempts INT NOT NULL DEFAULT 0, " +
            "locked_until BIGINT NOT NULL DEFAULT 0, " +
            "account_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE', " +
            "created_at DATETIME DEFAULT GETDATE()" +
            ")";

        String addAccountStatusColumn =
            "IF COL_LENGTH('dbo.Users', 'account_status') IS NULL " +
            "ALTER TABLE dbo.Users ADD account_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'";

        String createAdminAuthTable =
            "IF OBJECT_ID('dbo.AdminAuthorization', 'U') IS NULL " +
            "CREATE TABLE dbo.AdminAuthorization (" +
            "admin_id INT IDENTITY(1,1) PRIMARY KEY, " +
            "role_name VARCHAR(50) NOT NULL UNIQUE, " +
            "secret_salt VARBINARY(32) NOT NULL, " +
            "secret_hash VARBINARY(64) NOT NULL, " +
            "iterations INT NOT NULL DEFAULT 600000, " +
            "updated_at DATETIME NOT NULL DEFAULT GETDATE()" +
            ")";

        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {

            statement.execute(createUsersTable);
            statement.execute(addAccountStatusColumn);
            statement.execute(createAdminAuthTable);
            seedAdminSecretIfMissing(connection);

            System.out.println("SQL Server database connected successfully.");

        } catch (SQLException e) {
            System.err.println("Database initialization failed: " + e.getMessage());
        }
    }

    private static void seedAdminSecretIfMissing(Connection connection) throws SQLException {
        String checkSql = "SELECT COUNT(*) FROM dbo.AdminAuthorization WHERE role_name = 'SUPER_ADMIN'";
        try (PreparedStatement checkStmt = connection.prepareStatement(checkSql);
             ResultSet rs = checkStmt.executeQuery()) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }

        String envSecret = System.getenv("ADMIN_SECRET_KEY");
        if (envSecret == null || envSecret.isBlank()) {
            System.err.println("Warning: ADMIN_SECRET_KEY environment variable is not set. Admin login will remain disabled until configured.");
            return;
        }

        char[] secretChars = envSecret.toCharArray();
        byte[] salt = SaltGenerator.generateSalt();
        byte[] hash = PasswordHasher.hash(secretChars, salt, PasswordHasher.DEFAULT_ITERATIONS);

        String insertSql =
            "INSERT INTO dbo.AdminAuthorization (role_name, secret_salt, secret_hash, iterations) " +
            "VALUES ('SUPER_ADMIN', ?, ?, ?)";

        try (PreparedStatement insertStmt = connection.prepareStatement(insertSql)) {
            insertStmt.setBytes(1, salt);
            insertStmt.setBytes(2, hash);
            insertStmt.setInt(3, PasswordHasher.DEFAULT_ITERATIONS);
            insertStmt.executeUpdate();
            System.out.println("Administrator secret key initialized securely (PBKDF2 hashed).");
        } finally {
            Arrays.fill(secretChars, '\0');
            Arrays.fill(salt, (byte) 0);
            Arrays.fill(hash, (byte) 0);
        }
    }
}