package ca.wlu.cp460a;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipInputStream;

/**
 * Unzips the decrypted data and puts the original files back on disk.
 *
 * Runs right after decryption: decryption gives us a ZIP (as bytes), and this
 * turns it back into real files in whatever folder the user picks.
 */
public final class ZipExtractor {

    private ZipExtractor() {}

    /**
     * Unzips everything into outputDir. The folder gets created if it doesn't exist yet.
     *
     * Two safety rules:
     *   1. No file is allowed to land outside outputDir. A sketchy ZIP can contain names
     *      like "../../something", which would write files elsewhere on your computer.
     *      This trick is called "zip slip", and we block it.
     *   2. We never overwrite a file that's already there. If it exists, we stop.
     *
     * @return the files that got restored, in the order they were in the ZIP
     */
    public static List<Path> extract(byte[] zipBytes, Path outputDir) throws DecryptionException {
        List<Path> restored = new ArrayList<>();

        // Get the full, cleaned-up path of the output folder so we can compare against it
        Path root = outputDir.toAbsolutePath().normalize();

        try {
            Files.createDirectories(root);

            try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(zipBytes))) {
                ZipEntry entry;

                // Go through the ZIP one entry (file or folder) at a time
                while ((entry = zis.getNextEntry()) != null) {

                    // Work out where this entry would end up. normalize() resolves any "../"
                    Path target = root.resolve(entry.getName()).normalize();

                    // Zip slip check: if it ended up outside our folder, refuse it
                    if (!target.startsWith(root)) {
                        throw new DecryptionException(DecryptionException.Reason.INVALID_ARCHIVE,
                                "Unsafe path in archive: " + entry.getName());
                    }

                    if (entry.isDirectory()) {
                        Files.createDirectories(target);
                    } else {
                        // Make sure the parent folder exists, then write the file.
                        // Files.copy throws if the file already exists, which is what we want.
                        Files.createDirectories(target.getParent());
                        Files.copy(zis, target);
                        restored.add(target);
                    }
                    zis.closeEntry();
                }
            }
        } catch (FileAlreadyExistsException e) {
            throw new DecryptionException(DecryptionException.Reason.IO_ERROR,
                    "File already exists in output folder: " + e.getFile(), e);
        } catch (ZipException e) {
            // Decryption worked, but what came out isn't a proper ZIP
            throw new DecryptionException(DecryptionException.Reason.INVALID_ARCHIVE,
                    "Decrypted data is not a valid ZIP archive: " + e.getMessage(), e);
        } catch (IOException e) {
            throw new DecryptionException(DecryptionException.Reason.IO_ERROR,
                    "Could not write restored files: " + e.getMessage(), e);
        }

        // An empty archive is almost definitely a mistake, so call it out
        if (restored.isEmpty()) {
            throw new DecryptionException(DecryptionException.Reason.INVALID_ARCHIVE,
                    "Archive decrypted but contained no files.");
        }
        return restored;
    }
}
