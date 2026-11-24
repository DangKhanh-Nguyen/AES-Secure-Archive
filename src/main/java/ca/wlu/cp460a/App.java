package ca.wlu.cp460a;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.prefs.Preferences;

import javax.swing.JCheckBox;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.filechooser.FileNameExtensionFilter;

public class App {
    public static void main(String[] args) {
        String[] options = {"Encrypt", "Decrypt", "Cancel"};

        int choice = JOptionPane.showOptionDialog(
            null,
            "Choose an operation:",
            "AES Secure Archive",
            JOptionPane.DEFAULT_OPTION,
            JOptionPane.QUESTION_MESSAGE,
            null,
            options,
            options[0]
        );

        if (choice == 0) {
            encrypt();
        }
        else if (choice == 1) {
            decrypt();
        }
    }

    private static void encrypt() {
        Preferences prefs = Preferences.userNodeForPackage(App.class); //addedd because it is annoying have to search for the test file from Document
        JFileChooser chooser = new JFileChooser(
            prefs.get("lastFolder", System.getProperty("user.home"))
        );

        chooser.setMultiSelectionEnabled(true); //for selecting multi files
        int result = chooser.showOpenDialog(null);

        if (result == JFileChooser.APPROVE_OPTION) {
            prefs.put("lastFolder", chooser.getCurrentDirectory().getAbsolutePath());

            File[] files = chooser.getSelectedFiles();

            JPasswordField passwordField = new JPasswordField();

            int choice = JOptionPane.showConfirmDialog(
                null, passwordField, "Archive Password",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
            );

            if (choice != JOptionPane.OK_OPTION) {
                System.out.println("Password cancelled.");
                return;
            }

            char[] password = passwordField.getPassword();

            if (password.length == 0) {
                System.out.println("Password cannot be empty.");
                return;
            }

            System.out.println("Password accepted.");

            for (File file : files) {
                System.out.println("Selected: " + file.getAbsolutePath());
            }
            JFileChooser saveChooser = new JFileChooser();

            JCheckBox keepZip = new JCheckBox("Keep unencrypted ZIP");
            saveChooser.setAccessory(keepZip);

            saveChooser.setSelectedFile(new File("archive.zip"));
            saveChooser.setCurrentDirectory(chooser.getCurrentDirectory());

            if (saveChooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
                File output = saveChooser.getSelectedFile();

                if (!output.getName().toLowerCase().endsWith(".zip")) {
                    output = new File(output.getParentFile(),
                            output.getName() + ".zip");
                }

                if (output.exists()) {
                    System.out.println("File already exists. Please chose another name.");
                }
                else {
                    boolean encryptionSucceeded = false;
                    try {
                        ZipCreator.createZip(files, output);
                        
                        File encryptedOutput = new File(
                            output.getParentFile(), output.getName().replaceFirst("(?i)\\.zip$", ".asa")
                        );

                        AesEncryptor.encrypt(output, encryptedOutput, password);
                        encryptionSucceeded = true;

                        System.out.println("Encrypted file: "
                                + encryptedOutput.getAbsolutePath());

                       // System.out.println("ZIP saved: " + output.getAbsolutePath());
                    }
                    catch (IOException | GeneralSecurityException e) {
                        System.out.println("Archive error: " + e.getMessage());
                    }

                    finally {
                        try {
                            if (!keepZip.isSelected() || !encryptionSucceeded) {
                                if (!keepZip.isSelected() || !encryptionSucceeded) {
                                    Files.deleteIfExists(output.toPath());
                                }
                            }
                        } 
                        catch (IOException e) {
                            System.out.println(
                                "WARNING: Temporary ZIP could not be deleted: " + output.getAbsolutePath()
                            );
                        }
                    }

                }
            }
            Arrays.fill(password, '\0');
        } 
        else {
            System.out.println("No files selected.");
        }
    }

    private static void decrypt() {
        Preferences prefs = Preferences.userNodeForPackage(App.class);

        JFileChooser chooser = new JFileChooser(
            prefs.get("lastDecryptionLocation", System.getProperty("user.home"))
        );

        chooser.setDialogTitle("Select encrypted archive");
        chooser.setFileFilter(
            new FileNameExtensionFilter("AES Archive (*.asa)", "asa")
        );

        if (chooser.showOpenDialog(null) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File archive = chooser.getSelectedFile();
        prefs.put("lastDecryptionLocation",
            archive.getParentFile().getAbsolutePath());
        
        JPasswordField passwordField = new JPasswordField();

        int choice = JOptionPane.showConfirmDialog(
            null, passwordField, "Decryption Password",
            JOptionPane.OK_CANCEL_OPTION
        );

        if (choice != JOptionPane.OK_OPTION) return;

        char[] password = passwordField.getPassword();

        try {
            if (password.length == 0) {
                JOptionPane.showMessageDialog(null, "Password cannot be empty.");
                return;
            }

            JFileChooser folderChooser = new JFileChooser(
                prefs.get("lastDecryptionLocation", System.getProperty("user.home"))
            );
            folderChooser.setDialogTitle("Choose restoration folder");
            folderChooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);

            if (folderChooser.showOpenDialog(null) != JFileChooser.APPROVE_OPTION) {
                return;
            }

            prefs.put("lastDecryptionLocation",folderChooser.getSelectedFile().getAbsolutePath());

            try {
                var restored = ArchiveDecryptor.decryptAndRestore(
                    archive.toPath(),
                    password,
                    folderChooser.getSelectedFile().toPath()
                );

                JOptionPane.showMessageDialog(null,
                    "Restored " + restored.size() + " files.");

            }
            catch (DecryptionException e) {
                JOptionPane.showMessageDialog(null,
                    e.getMessage(), "Decryption Error",
                    JOptionPane.ERROR_MESSAGE);
            }

        } finally {
            Arrays.fill(password, '\0');
        }

    }

}