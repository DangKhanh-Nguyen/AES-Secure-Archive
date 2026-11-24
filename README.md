# AES Secure Archive

AES Secure Archive is a Java desktop archiving application developed for **CP460A Applied Cryptography** course at Wilfrid Laurier University

## 1. Project Overview

AES Secure Archive let users encrypt and decrypt files using the Advanced Encryption Standard (AES)

Selected files are packaged into a ZIP archive, encrypted with a password-derived AES key, and saved as a `.asa` file. The application can later decrypt the archive and restore the original files

## 2. Features

### Encryption
- Select multiple files
- Create a ZIP archive
- Encrypt using AES-256-GCM
- Password-based key generation
- Save encrypted archives as `.asa`
- Prevent accidental overwriting
- Automatically remove temporary ZIP files
- Optional **Keep unencrypted ZIP**

### Decryption
- Select an encrypted `.asa` archive
- Enter the original password
- Decrypt and restore files
- Detect incorrect passwords and modified archives
- Prevent overwriting existing files
- Protect against unsafe ZIP extraction paths
- Support SHA-256 verification of restored files

### User Interface
- Encrypt / Decrypt selection menu
- File and folder selection dialogs
- Remember previously selected locations
- Password entry dialogs
- Error and success messages

## 3. Technologies

| Component | Technology |
|---|---|
| Language | Java 22 |
| Build | Apache Maven |
| Interface | Java Swing |
| Encryption | Java Cryptography Architecture |
| Compression | Java ZIP API |
| Verification | SHA-256 |
| Packaging | JAR / jpackage |
| Version Control | Git / GitHub |

## 4. Encryption Specifications

| Parameter | Value |
|---|---|
| Algorithm | AES-256-GCM |
| Key derivation | PBKDF2WithHmacSHA256 |
| PBKDF2 iterations | 210,000 |
| AES key | 256 bits |
| Salt | 16 bytes |
| IV | 12 bytes |
| Authentication tag | 128 bits |

### Archive Format

`ASA1 (4 bytes) | Salt (16 bytes) | IV (12 bytes) | Ciphertext + GCM Tag`

The password and AES key are not stored in the archive.

The current implementation does not use the archive header as GCM Additional Authenticated Data (AAD).

## 5. Application Workflow

### Encryption

1. Launch the application and select **Encrypt**
2. Choose one or more files
3. Enter a password
4. Choose the output filename and location
5. Optionally check **Keep unencrypted ZIP**
6. The application creates and encrypts the archive
7. The encrypted `.asa` file is saved

By default, the temporary ZIP is deleted. If the checkbox is selected, the ZIP is retained after successful encryption

**Warning:** The retained ZIP is not encrypted

### Decryption

1. Launch the application and select **Decrypt**
2. Choose an existing `.asa` archive
3. Enter the correct password
4. Select a restoration folder
5. The application authenticates and decrypts the archive
6. The original files are extracted

Incorrect passwords or modified encrypted data cause authentication failure

## 6. Running the Application

### Requirements

- Java Development Kit 22
- Apache Maven (for building)

### Option A — VS Code

Open `App.java` and click **Run** above the `main()` function

### Option B — Runnable JAR

From the project directory, execute:

`mvn clean package`

Then:

`java -jar target/aes-secure-archive-1.0-SNAPSHOT.jar`

### Option C — Windows EXE

The application can be packaged using the JDK's `jpackage` tool

After building the JAR, run:

`jpackage --type app-image --name AES-Secure-Archive --input target --main-jar aes-secure-archive-1.0-SNAPSHOT.jar --main-class ca.wlu.cp460a.App --dest dist`

The generated executable is located at:

`dist/AES-Secure-Archive/AES-Secure-Archive.exe`

Double-click the executable to launch the application

The complete application folder, including `app/` and `runtime/`, must remain together. This package includes its own Java runtime

## 7. Source Code

| File | Responsibility |
|---|---|
| `App.java` | Application UI and workflow |
| `ZipCreator.java` | ZIP archive creation |
| `AesEncryptor.java` | AES encryption |
| `ArchiveFormat.java` | Shared cryptographic settings |
| `ArchiveDecryptor.java` | AES decryption |
| `ZipExtractor.java` | Restoring files |
| `FileVerifier.java` | SHA-256 comparison |
| `DecryptionException.java` | Error handling |
| `DecryptSelfTest.java` | Automated self-tests |

## 8. Testing

The application has been manually tested for:

- Multiple-file encryption
- Correct decryption and restoration
- Empty-file handling
- Wrong-password detection
- Overwrite prevention
- Temporary ZIP cleanup
- Optional ZIP retention
- File-location memory
- JAR and Windows EXE execution

The standalone decryption self-test also covers ciphertext tampering, invalid archives, unsafe extraction paths, and SHA-256 comparisons

**Automated self-test result: 14 passed, 0 failed.**

To execute these tests, run `DecryptSelfTest.java` through the Java extension in VS Code

These are standalone Java tests, not JUnit tests invoked by `mvn test`

## 9. Team Responsibilities

### Member 1: Dang Khanh Nguyen — Encryption
- File selection
- ZIP creation
- Password handling
- AES encryption
- Archive saving and cleanup

### Member 2: Naram Yashooa — Decryption
- AES decryption
- ZIP extraction
- File restoration
- Authentication error handling
- File verification and automated testing

### Shared Work
- Integration
- UI development
- Testing
- Documentation
- Presentation

## 10. Disclaimer

AES Secure Archive is an educational project demonstrating the use of cryptographic algorithms

It cannot be use as production-grade encryption software