# SecureAuth: Zero-Knowledge Password Authentication & Encrypted Vault

A defense-in-depth desktop password authentication system and zero-knowledge credential vault built with **Java 17 (Swing)**, **Apache Maven**, and **Microsoft SQL Server**.

---

## Overview

**SecureAuth** demonstrates modern cryptographic engineering and secure software design across four distinct security boundaries:
1. **Hardened User Authentication:** Salted `PBKDF2-HMAC-SHA-256` password hashing (`600,000` iterations), constant-time verification, and volatile memory clearing.
2. **Brute-Force Protection:** Persistent database-backed account lockouts (`5` failed attempts $\rightarrow$ `60`-second cooldown) and generic error responses to prevent username enumeration.
3. **Role-Based Administrator Access Control:** Principle of Least Privilege enforcement separating restricted audit views from privileged user metadata (`ACTIVE` / `SUSPENDED` status management), gated by a hashed Administrator Secret Key.
4. **Zero-Knowledge Encrypted Password Vault:** Client-side `AES-256-GCM` authenticated encryption derived from a separate Master Password that is never stored in the database.

---

## System Architecture

```text
+-------------------------------------------------------------------+
|                   Java Swing Presentation Layer (gui)             |
|  MainFrame | LoginFrame | RegisterFrame | AdminAccessFrame | Vault |
+---------------------------------+---------------------------------+
                                  |
                                  v
+-------------------------------------------------------------------+
|             Authentication & Session Management (auth)            |
|  LoginService | RegistrationService | AdminAuthService | VaultMgr |
+----------------+---------------------------------+----------------+
                 |                                 |
                 v                                 v
+---------------------------------+ +-------------------------------+
|    Cryptographic Engine (JCA)   | |  Data Access Layer (database) |
|  PBKDF2WithHmacSHA256 (600k)    | |  Parameterized JDBC Queries   |
|  AES/GCM/NoPadding (256-bit)    | |  SQL Server (SecurePasswordDB)|
|  SecureRandom Salt & 12B IV     | |  Environment-Injected Secrets |
+---------------------------------+ +-------------------------------+
```

### Package Structure

| Package | Key Classes | Responsibility |
| :--- | :--- | :--- |
| `(default)` | `Main.java` | Initializes database tables/admin secrets and starts the Swing Event Dispatch Thread. |
| `security` | `PasswordHasher`, `SaltGenerator`, `PasswordValidator`, `VaultCryptoService` | Cryptographic primitives: `SecureRandom` salts, PBKDF2 key stretching, constant-time comparisons, and AES-256-GCM encryption/decryption. |
| `auth` | `RegistrationService`, `LoginService`, `LoginAttemptManager`, `AdminAuthService`, `VaultSessionManager` | Orchestrates registration, login verification, brute-force lockouts, admin verification, and volatile vault session lifecycles. |
| `database` | `DatabaseConnection`, `UserRepository`, `AdminRepository`, `VaultRepository` | Manages environment-configured JDBC connections and SQL-injection-safe `PreparedStatement` queries. |
| `model` | `User`, `AdminUserView`, `VaultEntry` | Encapsulates domain entities with defensive `.clone()` copies on sensitive byte arrays. |
| `gui` | `MainFrame`, `LoginFrame`, `RegisterFrame`, `SecurityAnalysisFrame`, `AdminAccessFrame`, `DashboardFrame`, `VaultFrame`, `PasswordFieldToggle` | Desktop user interfaces featuring live password strength feedback, inline eye (`👁`/`🙈`) visibility toggles, and clipboard auto-clearing. |

---

## Cryptographic Specifications

| Security Control | Algorithm / Standard | Parameters & Implementation Details |
| :--- | :--- | :--- |
| **Login Password Hashing** | `PBKDF2WithHmacSHA256` | $600{,}000$ iterations, $256$-bit output, $16$-byte `SecureRandom` per-user salt. |
| **Hash Comparison** | `MessageDigest.isEqual` | Constant-time byte array comparison to eliminate timing side-channel leaks. |
| **Vault Key Derivation** | `PBKDF2WithHmacSHA256` | Derives a volatile $256$-bit AES `SecretKey` in RAM from the user's Master Password + unique `vault_salt`. |
| **Vault Credential Encryption** | `AES/GCM/NoPadding` | $256$-bit key, fresh $12$-byte `SecureRandom` IV (nonce) per entry, $128$-bit GCM authentication tag for tamper detection. |
| **Memory Hygiene** | `char[]` & `Arrays.fill` | Passwords are never stored in immutable `String` objects; arrays and key specs are zeroed inside `finally` blocks. |
| **Runtime Session Safety** | Auto-Lock & Clipboard Wipe | Vault auto-locks after $2$ minutes of inactivity; copied passwords auto-clear from the system clipboard after $15$ seconds. |

---

## Database Schema (`SecurePasswordDB`)

Hosted on **Microsoft SQL Server** (`SecurePasswordDB`), utilizing four normalized tables:

1. **`dbo.Users`**: Stores `user_id`, `username`, `salt` (`VARBINARY(32)`), `password_hash` (`VARBINARY(64)`), `iterations`, `failed_attempts`, `locked_until`, `account_status` (`ACTIVE`/`SUSPENDED`), and `created_at`.
2. **`dbo.AdminAuthorization`**: Stores the `SUPER_ADMIN` role's `secret_salt` and PBKDF2 `secret_hash` (never plaintext).
3. **`dbo.UserVaultConfig`**: Stores per-user `vault_salt`, `iterations`, and an AES-GCM encrypted canary (`verifier_iv`, `verifier_ciphertext`) to validate Master Password unlocks without storing the Master Password.
4. **`dbo.VaultEntries`**: Stores encrypted website credentials (`site_name`, `site_url`, `login_username`, `iv`, `ciphertext`, `notes`, `updated_at`) linked via foreign key to `dbo.Users`.

---

## Prerequisites & Setup

### 1. Requirements
* **Java Development Kit (JDK):** Java 17 or higher
* **Build Tool:** Apache Maven 3.8+
* **Database:** Microsoft SQL Server / SQL Server Express (TCP/IP enabled on port `14330`)

### 2. Database Initialization
Run the following setup script in SQL Server Management Studio (SSMS) to create the vault tables (the core `Users` and `AdminAuthorization` tables are also auto-verified on startup):

```sql
USE SecurePasswordDB;
GO

IF OBJECT_ID('dbo.UserVaultConfig', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.UserVaultConfig (
        user_id INT PRIMARY KEY,
        vault_salt VARBINARY(32) NOT NULL,
        iterations INT NOT NULL DEFAULT 600000,
        verifier_iv VARBINARY(16) NOT NULL,
        verifier_ciphertext VARBINARY(128) NOT NULL,
        created_at DATETIME NOT NULL DEFAULT GETDATE(),
        CONSTRAINT FK_VaultConfig_Users FOREIGN KEY (user_id)
            REFERENCES dbo.Users(user_id) ON DELETE CASCADE
    );
END
GO

IF OBJECT_ID('dbo.VaultEntries', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.VaultEntries (
        entry_id INT IDENTITY(1,1) PRIMARY KEY,
        user_id INT NOT NULL,
        site_name VARCHAR(150) NOT NULL,
        site_url VARCHAR(300) NULL,
        login_username VARCHAR(150) NOT NULL,
        iv VARBINARY(16) NOT NULL,
        ciphertext VARBINARY(MAX) NOT NULL,
        notes NVARCHAR(500) NULL,
        updated_at DATETIME NOT NULL DEFAULT GETDATE(),
        CONSTRAINT FK_VaultEntries_Users FOREIGN KEY (user_id)
            REFERENCES dbo.Users(user_id) ON DELETE CASCADE
    );
END
GO
```

### 3. Configure Environment Variables
Zero secrets are hardcoded in the repository. Set the following OS environment variables before running the application:

**Windows PowerShell (Persistent User Variables):**
```powershell
[System.Environment]::SetEnvironmentVariable("SQLSERVER_USER", "secureapp_user", "User")
[System.Environment]::SetEnvironmentVariable("SQLSERVER_PASSWORD", "YourStrongSqlPassword!", "User")
[System.Environment]::SetEnvironmentVariable("ADMIN_SECRET_KEY", "YourStrongAdminKey@2026", "User")
```
*(Restart your terminal or IDE after setting persistent environment variables so the JVM inherits them.)*

---

## Building & Running

Compile the project and launch the desktop GUI using Maven:

```powershell
mvn compile
mvn exec:java
```

To run automated unit tests:
```powershell
mvn test
```

---

## Security Threat Mitigations

* **Offline Brute-Force & Rainbow Tables:** Mitigated via unique $16$-byte `SecureRandom` salts and $600{,}000$-iteration `PBKDF2-HMAC-SHA-256`.
* **Online Credential Stuffing:** Mitigated via persistent $5$-attempt / $60$-second account lockouts and $3$-attempt admin key lockouts.
* **SQL Injection:** Eliminated by enforcing parameterized `PreparedStatement` queries across all repositories.
* **Database Tampering & Bit-Flipping:** Detected automatically by `AES-256-GCM` $128$-bit authentication tags (`AEADBadTagException`).
* **Shoulder Surfing & Clipboard Sniffing:** Mitigated via masked password rows with per-entry eye toggles (`👁`/`🙈`), $15$-second clipboard auto-clearing, and $2$-minute vault inactivity auto-locking.

The database is created automatically at `data/users.db`.

## Notes
The one-minute lockout and password-strength rules are classroom-demo implementations, not production policies. Use a sample password in the analysis screen, never a real password. A production system requires additional security review and protections.
