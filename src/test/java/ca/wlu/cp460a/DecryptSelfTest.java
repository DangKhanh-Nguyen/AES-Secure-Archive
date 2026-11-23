package ca.wlu.cp460a;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Tests for the decryption side (Person 2).
 *
 * Problem: you can't test decryption without something encrypted first, and Person 1's
 * encryptor might not be done yet. So there's a quick stand-in encryptor at the bottom,
 * written straight from our file spec. Once Person 1's real encryptor is merged,
 * delete the stand-in and test against their files instead.
 *
 * How to run it (no JUnit or extra setup needed):
 *   javac -d out $(find src -name "*.java")
 *   java -cp out ca.wlu.cp460a.DecryptSelfTest
 */
public class DecryptSelfTest {

    private static int passed = 0, failed = 0;

    public static void main(String[] args) throws Exception {
        Path work = Files.createTempDirectory("asa-test");
        try {
            // Make some test files: a normal text file, a random binary file, and an empty file
            // (the empty one is there to catch edge cases).
            Path inDir = Files.createDirectories(work.resolve("originals"));
            Path a = Files.writeString(inDir.resolve("notes.txt"), "Hello CP460 - AES Secure Archive\n");
            byte[] rnd = new byte[50_000];
            new SecureRandom().nextBytes(rnd);
            Path b = Files.write(inDir.resolve("image.bin"), rnd);
            Path c = Files.write(inDir.resolve("empty.dat"), new byte[0]);
            List<Path> originals = List.of(a, b, c);

            char[] password = "correct horse battery staple".toCharArray();
            byte[] asa = standInEncrypt(zip(originals), password);
            Path asaFile = Files.write(work.resolve("archive.asa"), asa);

            // Test 1: The normal case. Right password, untouched file.
            // Everything should decrypt, unzip, and match the originals exactly.
            Path out = work.resolve("restored");
            List<Path> restored = ArchiveDecryptor.decryptAndRestore(asaFile, password, out);
            check("restores 3 files", restored.size() == 3);
            List<FileVerifier.Result> results = FileVerifier.verify(originals, out);
            results.forEach(r -> System.out.println("    " + r));
            check("all hashes match", FileVerifier.allMatch(results));

            // Test 2: Wrong password should fail the tamper check, not give back garbage.
            expect("wrong password", DecryptionException.Reason.AUTHENTICATION_FAILED,
                    () -> ArchiveDecryptor.decrypt(asa, "wrong".toCharArray()));

            // Test 3: Change ONE bit in the encrypted data. GCM should catch it.
            byte[] tampered = asa.clone();
            tampered[ArchiveFormat.HEADER_LENGTH + 10] ^= 0x01;
            expect("tampered ciphertext", DecryptionException.Reason.AUTHENTICATION_FAILED,
                    () -> ArchiveDecryptor.decrypt(tampered, password));

            // Test 4: Mess with the tag itself (the last 16 bytes). Should also be caught.
            byte[] badTag = asa.clone();
            badTag[badTag.length - 1] ^= 0x01;
            expect("tampered tag", DecryptionException.Reason.AUTHENTICATION_FAILED,
                    () -> ArchiveDecryptor.decrypt(badTag, password));

            // Test 5: Change the salt. That gives a different key, so it should fail too.
            byte[] badSalt = asa.clone();
            badSalt[ArchiveFormat.MAGIC_LENGTH] ^= 0x01;
            expect("tampered salt", DecryptionException.Reason.AUTHENTICATION_FAILED,
                    () -> ArchiveDecryptor.decrypt(badSalt, password));

            // Test 6: File doesn't start with "ASA1", so it's not one of ours.
            byte[] badMagic = asa.clone();
            badMagic[0] = 'X';
            expect("bad magic", DecryptionException.Reason.INVALID_FORMAT,
                    () -> ArchiveDecryptor.decrypt(badMagic, password));

            // Test 7: File is cut off (only 20 bytes), way too small to be real.
            expect("truncated file", DecryptionException.Reason.INVALID_FORMAT,
                    () -> ArchiveDecryptor.decrypt(java.util.Arrays.copyOf(asa, 20), password));

            // Test 8: A sketchy ZIP that tries to write "../evil.txt" outside the output folder.
            // The extractor should refuse it, and no file should escape.
            byte[] evilZip = zipRaw("../evil.txt", "pwned".getBytes(StandardCharsets.UTF_8));
            byte[] evilAsa = standInEncrypt(evilZip, password);
            expect("zip slip blocked", DecryptionException.Reason.INVALID_ARCHIVE,
                    () -> ArchiveDecryptor.decryptAndRestore(
                            Files.write(work.resolve("evil.asa"), evilAsa), password, work.resolve("evil-out")));
            check("no file escaped output dir", !Files.exists(work.resolve("evil.txt")));

            // Test 9: Restore into a folder that already has these files.
            // We should stop instead of overwriting anything.
            expect("no overwrite", DecryptionException.Reason.IO_ERROR,
                    () -> ArchiveDecryptor.decryptAndRestore(asaFile, password, out));

            // Test 10: The REAL end-to-end check, using Person 1's actual code.
            // ZipCreator zips the files, AesEncryptor encrypts them, then our side decrypts and verifies.
            java.io.File realZip = work.resolve("real.zip").toFile();
            java.io.File realAsa = work.resolve("real.asa").toFile();
            ZipCreator.createZip(originals.stream().map(Path::toFile).toArray(java.io.File[]::new), realZip);
            AesEncryptor.encrypt(realZip, realAsa, password.clone()); // clone: their code wipes the password
            Path realOut = work.resolve("real-restored");
            ArchiveDecryptor.decryptAndRestore(realAsa.toPath(), password, realOut);
            check("Person 1's encryptor -> our decryptor: all files match",
                    FileVerifier.allMatch(FileVerifier.verify(originals, realOut)));

            // Test 11: Person 1's file with the wrong password, and with a flipped IV byte
            byte[] realBytes = Files.readAllBytes(realAsa.toPath());
            expect("Person 1's file, wrong password", DecryptionException.Reason.AUTHENTICATION_FAILED,
                    () -> ArchiveDecryptor.decrypt(realBytes, "nope".toCharArray()));
            byte[] badIv = realBytes.clone();
            badIv[ArchiveFormat.MAGIC_LENGTH + ArchiveFormat.SALT_LENGTH] ^= 0x01;
            expect("Person 1's file, tampered IV", DecryptionException.Reason.AUTHENTICATION_FAILED,
                    () -> ArchiveDecryptor.decrypt(badIv, password));

        } finally {
            try (Stream<Path> s = Files.walk(work)) {
                s.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
            }
        }

        System.out.println("\n" + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    // ---------- Stand-in encryptor (temporary, until Person 1's real one is merged) ----------
    // Does exactly what our spec says: random salt + IV, build the header, encrypt with AES-GCM,
    // then glue it all together as  "ASA1" | salt | IV | encrypted data + tag

    static byte[] standInEncrypt(byte[] plaintext, char[] password) throws Exception {
        SecureRandom rng = new SecureRandom();
        byte[] salt = new byte[ArchiveFormat.SALT_LENGTH];
        byte[] iv = new byte[ArchiveFormat.IV_LENGTH];
        rng.nextBytes(salt);
        rng.nextBytes(iv);

        ByteArrayOutputStream header = new ByteArrayOutputStream();
        header.write(ArchiveFormat.MAGIC);
        header.write(salt);
        header.write(iv);
        byte[] headerBytes = header.toByteArray();

        Cipher cipher = Cipher.getInstance(ArchiveFormat.CIPHER);
        cipher.init(Cipher.ENCRYPT_MODE, ArchiveFormat.deriveKey(password, salt),
                new GCMParameterSpec(ArchiveFormat.TAG_LENGTH_BITS, iv));
        if (ArchiveFormat.HEADER_AS_AAD) cipher.updateAAD(headerBytes);
        byte[] ct = cipher.doFinal(plaintext);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(headerBytes);
        out.write(ct);
        return out.toByteArray();
    }

    // Zips up a list of files in memory (same idea as what Person 1's code will do)
    static byte[] zip(List<Path> files) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(bos)) {
            for (Path f : files) {
                zos.putNextEntry(new ZipEntry(f.getFileName().toString()));
                Files.copy(f, zos);
                zos.closeEntry();
            }
        }
        return bos.toByteArray();
    }

    // Makes a ZIP with one entry and whatever name we want. Used to build the sketchy zip-slip test file
    static byte[] zipRaw(String name, byte[] content) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(bos)) {
            zos.putNextEntry(new ZipEntry(name));
            zos.write(content);
            zos.closeEntry();
        }
        return bos.toByteArray();
    }

    // ---------- Small helpers so we don't need a testing library ----------

    interface Action { void run() throws Exception; }

    // Prints PASS or FAIL for one test and keeps count
    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (ok) passed++; else failed++;
    }

    // Runs something we EXPECT to fail, and checks that it failed for the right reason
    static void expect(String name, DecryptionException.Reason reason, Action action) {
        try {
            action.run();
            check(name + " (expected " + reason + ", but succeeded)", false);
        } catch (DecryptionException e) {
            boolean ok = e.getReason() == reason;
            check(name + " -> " + e.getReason() + (ok ? "" : " (expected " + reason + ")")
                    + ": " + e.getMessage(), ok);
        } catch (Exception e) {
            check(name + " threw unexpected " + e, false);
        }
    }
}
