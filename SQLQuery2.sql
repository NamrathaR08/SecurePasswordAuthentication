USE SecurePasswordDB;
GO
CREATE TABLE Users (
    user_id INT IDENTITY(1,1) PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(256) NOT NULL,
    password_salt VARCHAR(100) NOT NULL,
    created_at DATETIME DEFAULT GETDATE()
);
GO
CREATE TABLE Saved_Credentials (
    credential_id INT IDENTITY(1,1) PRIMARY KEY,
    user_id INT NOT NULL,
    website_name VARCHAR(150) NOT NULL,
    website_url VARCHAR(500),
    encrypted_username VARCHAR(MAX) NOT NULL,
    encrypted_password VARCHAR(MAX) NOT NULL,
    encryption_salt VARCHAR(100) NOT NULL,
    iv VARCHAR(100) NOT NULL,
    created_at DATETIME DEFAULT GETDATE(),
    FOREIGN KEY (user_id) REFERENCES Users(user_id)
);
GO