package ca.wlu.cp460a;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.CipherOutputStream;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

public class AesEncryptor {
    private static final int ITERATIONS = 210000;

    public static void encrypt(File inputZip, File outputFile, char[] password) throws IOException, GeneralSecurityException {
        SecureRandom random = new SecureRandom(); //Random salt and IV
        byte[] salt = new byte[16];
        byte[] iv = new byte[12];
        random.nextBytes(salt);
        random.nextBytes(iv);

        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, 256); // Convert password into a 256-bit AES key
        byte[] keyBytes;
        
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            keyBytes = factory.generateSecret(spec).getEncoded();
        } 
        finally {
            spec.clearPassword();
        }

        try {
            SecretKey key = new SecretKeySpec(keyBytes, "AES");

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding"); // Configure AES encryption
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, iv));

            boolean created = false;

            try {
                //make encrypted output not overwrite
                try (OutputStream out = Files.newOutputStream(outputFile.toPath(), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
                    created = true;

                    out.write(new byte[]{'A', 'S', 'A', '1'});
                    out.write(salt);
                    out.write(iv);

                    //encrypt
                    try (CipherOutputStream encrypted = new CipherOutputStream(out, cipher)) {
                        Files.copy(inputZip.toPath(), encrypted);
                    }
                }

            }
            catch (IOException e) {
                if (created) {
                    try {
                        Files.deleteIfExists(outputFile.toPath());
                    } 
                    catch (IOException cleanupError) {
                        e.addSuppressed(cleanupError);
                    }
                }
                throw e;
            }
        }
        finally {
            Arrays.fill(keyBytes, (byte) 0);
        }
    }
}
