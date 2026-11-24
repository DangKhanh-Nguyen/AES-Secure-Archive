# AES Secure Archive

A Java desktop application developed for **CP460A Applied Cryptography** course at Wilfrid Laurier University.

## 1. Project Overview

AES Secure Archive is a file encryption and decryption application that let users to protect multiple files using the Advanced Encryption Standard (AES).

The application packages selected files into a ZIP archive, encrypts the archive using a password-derived AES key, and saves the result as an `.asa` file.

Users can later decrypt the archive with the correct password and restore the original files.

## 2. Features

### Encryption
- Select multiple files using a file picker.
- Create a ZIP archive from selected files.
- Enter a password for encryption.
- Derive an AES-256 key using PBKDF2.
- Encrypt the archive using AES-GCM.
- Save the encrypted archive in `.asa` format.
- Prevent accidental overwriting.
- Automatically delete temporary unencrypted ZIP files.
- Remember the previously selected folder.

### Decryption
- Read encrypted `.asa` archives.
- Reconstruct the AES key using the password and stored salt.
- Decrypt and authenticate archive contents.
- Restore original files through ZIP extraction.
- Detect incorrect passwords and modified ciphertext.
- Prevent overwriting existing restored files.
- Prevent unsafe ZIP extraction paths.
- Verify restored files using SHA-256 hashes.

**Note:** Decryption functionality is implemented, but integration into the main application interface is still pending.

## 3. Technologies

| Component | Technology |
|---|---|
| Programming language | Java 22 |
| Build tool | Apache Maven |
| User interface | Java Swing |
| Encryption | Java Cryptography Architecture |
| File compression | Java ZIP API |
| File verification | SHA-256 |
| Version control | Git and GitHub |
| Development environment | Visual Studio Code |

## 4. Cryptographic Specifications

| Parameter | Value |
|---|---|
| Algorithm | AES-256-GCM |
| Key derivation | PBKDF2WithHmacSHA256 |
| PBKDF2 iterations | 210,000 |
| Key length | 256 bits |
| Salt length | 16 bytes |
| IV length | 12 bytes |
| Authentication tag | 128 bits |

### Encrypted File Format

`ASA1 (4 bytes) | Salt (16 bytes) | IV (12 bytes) | Ciphertext + GCM Tag`

The `ASA1` header identifies the archive format.

The salt and IV are stored with the encrypted data to support decryption. The password and encryption key are not stored in the archive.

The current implementation does not use the header as GCM Additional Authenticated Data (AAD).

## 5. Application Workflow

### Encryption

1. Select one or more files.
2. Enter an encryption password.
3. Choose the archive's destination and filename.
4. Package the selected files into a ZIP archive.
5. Derive an AES key from the password.
6. Encrypt the ZIP archive using AES-GCM.
7. Save the result as an `.asa` file.
8. Delete the temporary ZIP archive.

Original files remain unchanged.

### Decryption

1. Select an encrypted `.asa` file.
2. Enter the original password.
3. Read the salt and IV from the archive.
4. Derive the AES decryption key.
5. Authenticate and decrypt the archive.
6. Extract the ZIP contents into the selected destination.
7. Optionally compare SHA-256 hashes against the original files.

Incorrect passwords or modified encrypted data cause authentication failure.

## 6. Running the Application

### Requirements

- Java Development Kit 22
- Apache Maven
- Visual Studio Code with Java Extension Pack (recommended)

### Instructions

1. Clone the GitHub repository.
2. Open the project folder in VS Code.
3. Open a terminal in the project directory.
4. Compile the application using `mvn compile`.
5. Open `src/main/java/ca/wlu/cp460a/App.java`.
6. Click **Run** above the `main()` method.

The current application interface supports encryption. Decryption will be accessible through the interface after integration.

## 7. Source Code Structure

| File | Responsibility |
|---|---|
| `App.java` | Main interface and encryption workflow |
| `ZipCreator.java` | Creates ZIP archives |
| `AesEncryptor.java` | Encrypts archives using AES |
| `ArchiveFormat.java` | Defines shared archive specifications |
| `ArchiveDecryptor.java` | Decrypts encrypted archives |
| `ZipExtractor.java` | Extracts restored files |
| `FileVerifier.java` | Compares SHA-256 hashes |
| `DecryptionException.java` | Handles decryption errors |
| `DecryptSelfTest.java` | Tests decryption and restoration |

## 8. Testing

The encryption component has been manually tested for file selection, archive creation, encryption, overwrite prevention, and temporary-file cleanup.

The decryption component includes a standalone self-test covering:

- Successful decryption and restoration
- SHA-256 verification
- Incorrect passwords
- Modified ciphertext, authentication tags, salt, and IV
- Invalid or truncated archive formats
- Unsafe ZIP extraction paths
- Overwrite prevention
- Compatibility with the actual encryption implementation

The teammate reported **14 tests passed with 0 failures**.

These tests use a standalone Java test runner rather than JUnit, so `mvn test` does not automatically execute them.

## 9. Team Responsibilities

**Member 1 — Encryption**

- File selection
- ZIP creation
- Password handling
- AES encryption
- Encrypted archive saving
- Temporary-file cleanup

**Member 2 — Decryption**

- AES decryption
- Archive extraction
- File restoration
- Error handling
- SHA-256 verification
- Decryption testing

**Shared Responsibilities**

- Integration testing
- Interface improvements
- Documentation
- Presentation and demonstration

## 10. Development Status

**Completed:**
- Core encryption functionality
- Core decryption functionality
- Archive format compatibility testing
- Basic file management and error handling

**Remaining:**
- Merge and integrate both branches
- Connect decryption to the application interface
- Final end-to-end application testing
- Presentation and demonstration

**Possible future enhancement:** Optional checkbox to keep the unencrypted ZIP archive.

## 11. Disclaimer

This application was developed as an educational project to demonstrate modern cryptographic algorithms and their practical applications.

It is not intended to replace production-grade encryption software.