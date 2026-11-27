# Secure Password Authentication System Using Hashing

Java Swing + SQLite implementation for the CNS synopsis.

## Features
- Registration and login
- PBKDF2-HMAC-SHA-256 with a unique random salt per account
- Basic password-strength feedback
- SQLite stores username, salt, derived hash and iteration count (not plaintext passwords)
- Five failed attempts trigger a one-minute demonstration lockout
- Hashing and salting comparison screen

## Requirements
- JDK 17 or newer
- Maven 3.8 or newer
- VS Code with Java Extension Pack, or another Maven-capable IDE

## Run
Open a terminal in this project folder and run:

```bash
mvn clean compile
mvn exec:java
```

The database is created automatically at `data/users.db`.

## Notes
The one-minute lockout and password-strength rules are classroom-demo implementations, not production policies. Use a sample password in the analysis screen, never a real password. A production system requires additional security review and protections.
