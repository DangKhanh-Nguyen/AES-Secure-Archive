package ca.wlu.cp460a;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.List;
import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Person 2's main class: takes an encrypted .asa file and turns it back into the original files.
 *
 * For the UI, you really only need decryptAndRestore(). The other methods are the
 * individual steps, split out so they're easier to test and explain.
 */
public final class ArchiveDecryptor {

    // Only static methods here, so no need to ever create one
    private ArchiveDecryptor() {}

    /**
     * The whole thing in one call: decrypt the .asa file, then unzip it into outputDir.
     * This is what the "Decrypt" button should call.
     *
     * @return the list of files that got restored
     */
    public static List<Path> decryptAndRestore(Path encryptedFile, char[] password, Path outputDir)
            throws DecryptionException {
        byte[] zipBytes = decryptFile(encryptedFile, password);
        try {
            return ZipExtractor.extract(zipBytes, outputDir);
        } finally {
            // Clear the decrypted data out of memory once the files are written
            Arrays.fill(zipBytes, (byte) 0);
        }
    }

    /** Reads the .asa file from disk and decrypts it. You get back the ZIP as bytes. */
    public static byte[] decryptFile(Path encryptedFile, char[] password) throws DecryptionException {
        byte[] data;
        try {
            data = Files.readAllBytes(encryptedFile);
        } catch (IOException e) {
            throw new DecryptionException(DecryptionException.Reason.IO_ERROR,
                    "Could not read file: " + encryptedFile.getFileName(), e);
        }
        return decrypt(data, password);
    }

    /**
     * The actual decryption. Takes the raw bytes of an .asa file and gives back the ZIP bytes.
     *
     * If the password is wrong, or even one byte of the file was changed, GCM's tamper
     * check fails and we throw AUTHENTICATION_FAILED instead of returning garbage.
     */
    public static byte[] decrypt(byte[] data, char[] password) throws DecryptionException {

        // Step 1: Quick sanity checks first.
        // Turning the password into a key is slow on purpose, so if the file
        // obviously isn't ours, we bail out early and skip that work.
        if (data.length < ArchiveFormat.MIN_FILE_LENGTH) {
            throw new DecryptionException(DecryptionException.Reason.INVALID_FORMAT,
                    "File is too short to be an AES Secure Archive (" + data.length + " bytes).");
        }
        byte[] magic = Arrays.copyOfRange(data, 0, ArchiveFormat.MAGIC_LENGTH);
        if (!Arrays.equals(magic, ArchiveFormat.MAGIC)) {
            throw new DecryptionException(DecryptionException.Reason.INVALID_FORMAT,
                    "Not an AES Secure Archive (missing ASA1 header).");
        }

        // Step 2: Split the header into its pieces.
        // Layout reminder: "ASA1" | salt | IV | encrypted data + tag
        int offset = ArchiveFormat.MAGIC_LENGTH;
        byte[] salt = Arrays.copyOfRange(data, offset, offset + ArchiveFormat.SALT_LENGTH);
        offset += ArchiveFormat.SALT_LENGTH;
        byte[] iv = Arrays.copyOfRange(data, offset, offset + ArchiveFormat.IV_LENGTH);
        offset += ArchiveFormat.IV_LENGTH;
        // offset is now 32, which is exactly where the encrypted data starts

        // Step 3: Rebuild the key from the password + salt, then decrypt.
        try {
            SecretKey key = ArchiveFormat.deriveKey(password, salt);

            Cipher cipher = Cipher.getInstance(ArchiveFormat.CIPHER);
            cipher.init(Cipher.DECRYPT_MODE, key,
                    new GCMParameterSpec(ArchiveFormat.TAG_LENGTH_BITS, iv));

            // Include the header in the tamper check (has to match what encryption did)
            if (ArchiveFormat.HEADER_AS_AAD) {
                cipher.updateAAD(data, 0, ArchiveFormat.HEADER_LENGTH);
            }

            // doFinal() decrypts AND checks the tag. If the tag doesn't match,
            // it throws AEADBadTagException and we never see any decrypted data.
            return cipher.doFinal(data, offset, data.length - offset);

        } catch (AEADBadTagException e) {
            // This is the wrong-password / tampered-file case
            throw new DecryptionException(DecryptionException.Reason.AUTHENTICATION_FAILED,
                    "Decryption failed: wrong password, or the archive has been modified.", e);
        } catch (GeneralSecurityException e) {
            // Any other crypto error (shouldn't really happen with a valid file)
            throw new DecryptionException(DecryptionException.Reason.INVALID_FORMAT,
                    "Decryption error: " + e.getMessage(), e);
        }
    }
}
