package ca.wlu.cp460a;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * All the "rules" of our .asa file format live here, in one place.
 *
 * Both halves of the project use this class: encryption (Person 1) and decryption (Person 2).
 * If we each hard-coded our own numbers, one tiny mismatch (like a different salt size)
 * would break everything. So: change a value here, and it changes for both of us.
 *
 * What an .asa file looks like, byte by byte:
 *
 *   "ASA1" (4 bytes) | salt (16 bytes) | IV (12 bytes) | encrypted data + GCM tag (16 bytes)
 *
 * Once you decrypt the encrypted part, what you get back is a regular ZIP file.
 */
public final class ArchiveFormat {

    // Nobody should ever do "new ArchiveFormat()". It's just a holder for constants.
    private ArchiveFormat() {}

    // The first 4 bytes of every .asa file. It's like a name tag that says
    // "yep, this is one of ours". If it's missing, we know right away it's the wrong file.
    public static final byte[] MAGIC = "ASA1".getBytes(StandardCharsets.US_ASCII);

    // Sizes of each piece of the file
    public static final int MAGIC_LENGTH = 4;
    public static final int SALT_LENGTH = 16;  // random bytes mixed into the password
    public static final int IV_LENGTH = 12;    // random "starting point" for AES-GCM (12 is the standard size)
    public static final int TAG_LENGTH_BITS = 128;                  // GCM's tamper check, 128 bits...
    public static final int TAG_LENGTH_BYTES = TAG_LENGTH_BITS / 8; // ...which is 16 bytes

    // Everything before the encrypted data: 4 + 16 + 12 = 32 bytes
    public static final int HEADER_LENGTH = MAGIC_LENGTH + SALT_LENGTH + IV_LENGTH;

    // The smallest a real .asa file can possibly be: header + tag = 48 bytes.
    // (Even if you encrypted nothing at all, GCM would still add a 16-byte tag.)
    public static final int MIN_FILE_LENGTH = HEADER_LENGTH + TAG_LENGTH_BYTES;

    // AES in GCM mode. GCM encrypts AND checks for tampering at the same time,
    // which is why a wrong password or an edited file fails instead of giving junk back.
    // "NoPadding" is normal for GCM, since it doesn't need padding.
    public static final String CIPHER = "AES/GCM/NoPadding";

    // How we turn a password into an actual AES key. PBKDF2 runs the password through
    // SHA-256 210,000 times on purpose, so someone trying to guess passwords has to do
    // all that work for every single guess.
    public static final String KDF = "PBKDF2WithHmacSHA256";
    public static final int KDF_ITERATIONS = 210_000;
    public static final int KEY_LENGTH_BITS = 256; // AES-256

    /**
     * Should the header (the first 32 bytes) also be protected from tampering?
     *
     * When this is true, the header gets fed into GCM's tamper check too. So if someone edits
     * the salt or IV, decryption fails instead of quietly doing something weird.
     *
     * IMPORTANT: encryption and decryption have to agree on this. If one side uses it
     * and the other doesn't, decryption fails every time, even with the right password.
     *
     * Set to false because AesEncryptor doesn't do this right now (no updateAAD call).
     * The encrypted data is still fully tamper-checked either way. And if someone edits
     * the salt or IV, decryption still fails, because you'd get the wrong key or IV.
     * If we ever want it on, flip this to true AND add cipher.updateAAD(header) to AesEncryptor.
     */
    public static final boolean HEADER_AS_AAD = false;

    /**
     * Turns a password + salt into a 256-bit AES key.
     *
     * Same password + same salt = same key every time. That's how decryption is able to
     * rebuild the exact key that was used to encrypt (the salt is stored in the file).
     */
    public static SecretKey deriveKey(char[] password, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, KDF_ITERATIONS, KEY_LENGTH_BITS);
        try {
            byte[] keyBytes = SecretKeyFactory.getInstance(KDF).generateSecret(spec).getEncoded();
            return new SecretKeySpec(keyBytes, "AES");
        } finally {
            // Wipe the password copy from memory once we're done with it
            spec.clearPassword();
        }
    }
}
