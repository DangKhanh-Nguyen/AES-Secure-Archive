# AES Secure Archive

A Java encryption desktop application developed for **CP460A Applied Cryptography** course at Wilfrid Laurier University.

## Project Overview

AES Secure Archive let users to select files, package them into a ZIP archive, and encrypt files using AES. The encrypted files can later be decrypted to restore the original files.

## Features

**Implemented**
- Multiple-file selection using JFileChooser
- ZIP archive creation
- Password input
- AES-256-GCM encryption
- Password-based key derivation using PBKDF2
- Encrypted archive saving (`.zip.aes`)
- Prevention of overwriting existing archives
- Automatic temporary ZIP cleanup
- Remember last selected folder

**In Development**
- AES decryption
- ZIP extraction and file restoration
- Incorrect-password and tampering detection
- File integrity verification

## Technologies

- Java 22
- Apache Maven
- Java Swing
- Java Cryptography Architecture (JCA)

## Encryption Specifications

| Parameter | Value |
|---|---|
| Algorithm | AES-256-GCM |
| Key derivation | PBKDF2WithHmacSHA256 |
| Iterations | 210,000 |
| Salt | 16 bytes |
| IV | 12 bytes |
| Authentication tag | 128 bits |

Encrypted file structure:

`ASA1 (4 bytes) | Salt (16 bytes) | IV (12 bytes) | Ciphertext + Authentication Tag`

The password is not stored in the encrypted archive.

## Running the Application

**Requirements:** Java 22 and Maven.

1. Clone the repository.
2. Open the project folder in VS Code.
3. Compile using `mvn compile`.
4. Open `App.java`.
5. Run using the Java extension's **Run** option above `main()`.

### Current Workflow

1. Select one or more files.
2. Enter an archive password.
3. Choose the output location and filename.
4. The application creates a ZIP archive.
5. AES encrypts the ZIP using a password-derived key.
6. The encrypted archive is saved.
7. The temporary unencrypted ZIP is deleted.

Original selected files remain unchanged.

## Source Code

- `App.java` — User interface and application workflow
- `ZipCreator.java` — ZIP archive creation
- `AesEncryptor.java` — AES encryption and key derivation

Decryption components will be added during integration.

## Project Status

Encryption functionality has been implemented and tested. Complete encryption/decryption verification will take place after both project components are integrated.

## Contributors

- **Dang Khanh Nguyen:** File selection, ZIP creation, password handling, AES encryption, archive saving
- **Naram Yashooa:** AES decryption, ZIP extraction, file restoration, verification

## Future Improvements

- Optional checkbox to retain the unencrypted ZIP
- Improved error messages and interface
- Additional verification tests

## Disclaimer

AES Secure Archive Application is an educational demonstration of cryptographic techniques and is not intended as production-grade security software.