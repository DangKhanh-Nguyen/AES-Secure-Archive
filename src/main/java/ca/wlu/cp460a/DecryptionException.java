package ca.wlu.cp460a;

/**
 * The error we throw whenever decrypting or restoring an archive goes wrong.
 *
 * It always comes with a Reason, so the UI can show the right message
 * (e.g. "wrong password" vs "that's not even an .asa file").
 */
public class DecryptionException extends Exception {

    // Java wants this on any Exception class. You can ignore it.
    private static final long serialVersionUID = 1L;

    /** The different ways things can fail. */
    public enum Reason {
        /** Not one of our files: it doesn't start with "ASA1", or it's way too small. */
        INVALID_FORMAT,

        /**
         * The tamper check failed. Either the password is wrong, or someone changed
         * the file. (GCM can't tell which one, so we just say it could be either.)
         */
        AUTHENTICATION_FAILED,

        /** Decryption worked, but the ZIP inside is broken or is trying something sketchy. */
        INVALID_ARCHIVE,

        /** Something went wrong reading or writing files on disk. */
        IO_ERROR
    }

    private final Reason reason;

    public DecryptionException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    // Same as above, but also keeps the original error around for debugging
    public DecryptionException(Reason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
