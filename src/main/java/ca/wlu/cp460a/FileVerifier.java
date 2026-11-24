package ca.wlu.cp460a;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * Proves the restored files are EXACTLY the same as the originals. This is for demo step 5.
 *
 * How: we take a SHA-256 hash of each file. A hash is basically a fingerprint. If even a single
 * byte is different, the fingerprint is totally different. So matching hashes = identical files.
 */
public final class FileVerifier {

    private FileVerifier() {}

    /**
     * The result for one file: the original, its restored copy, and both of their hashes.
     * If the restored file is missing, restoredHash is null.
     */
    public record Result(Path original, Path restored, String originalHash, String restoredHash) {

        /** True if both fingerprints match, meaning the files are identical. */
        public boolean matches() {
            return originalHash != null && originalHash.equals(restoredHash);
        }

        // Prints a short line like:  OK       notes.txt  sha256=a115fe05e0f8bb05...
        @Override
        public String toString() {
            String status = matches() ? "OK      " : "MISMATCH";
            return status + " " + original.getFileName() + "  sha256=" + shortHash(restoredHash);
        }

        // The full hash is 64 characters, so only show the first 16 to keep things readable
        private static String shortHash(String h) {
            return h == null ? "(missing)" : h.substring(0, 16) + "...";
        }
    }

    /** Gets the SHA-256 fingerprint of a file, as a hex string. */
    public static String sha256(Path file) throws IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");

            // Read the file in small chunks so big files don't eat up all the memory
            try (InputStream in = Files.newInputStream(file)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) {
                    md.update(buf, 0, n);
                }
            }
            return HexFormat.of().formatHex(md.digest());
        } catch (NoSuchAlgorithmException e) {
            // Every Java install has SHA-256, so this basically can't happen
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    /**
     * For each original file, finds the restored file with the same name in restoredDir
     * and compares their fingerprints. If a restored file is missing, it counts as a mismatch.
     */
    public static List<Result> verify(List<Path> originals, Path restoredDir) throws IOException {
        List<Result> results = new ArrayList<>();
        for (Path original : originals) {
            Path restored = restoredDir.resolve(original.getFileName().toString());
            String origHash = sha256(original);
            String restHash = Files.isRegularFile(restored) ? sha256(restored) : null;
            results.add(new Result(original, restored, origHash, restHash));
        }
        return results;
    }

    /** Quick yes/no: did every single file match? */
    public static boolean allMatch(List<Result> results) {
        return !results.isEmpty() && results.stream().allMatch(Result::matches);
    }
}
