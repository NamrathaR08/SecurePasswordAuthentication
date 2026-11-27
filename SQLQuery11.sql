USE SecurePasswordDB;
GO

DROP TABLE dbo.Users;
GO

CREATE TABLE dbo.Users (
    user_id INT IDENTITY(1,1) PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    salt VARBINARY(32) NOT NULL,
    password_hash VARBINARY(64) NOT NULL,
    iterations INT NOT NULL DEFAULT 600000,
    failed_attempts INT NOT NULL DEFAULT 0,
    locked_until BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME DEFAULT GETDATE()
);
GO

-- Restore the foreign key
ALTER TABLE dbo.Saved_Credentials
ADD CONSTRAINT FK_SavedCredentials_Users
FOREIGN KEY (user_id) REFERENCES dbo.Users(user_id);
GO