package ca.wlu.cp460a;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.prefs.Preferences;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;

public class App {
    public static void main(String[] args) {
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

            // Temporary until encryption is implemented
            

            for (File file : files) {
                System.out.println("Selected: " + file.getAbsolutePath());
            }
            JFileChooser saveChooser = new JFileChooser();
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
                    try {
                        ZipCreator.createZip(files, output);
                        
                        File encryptedOutput = new File(
                            output.getParentFile(), output.getName().replaceFirst("(?i)\\.zip$", ".asa")
                        );

                        AesEncryptor.encrypt(output, encryptedOutput, password);

                        System.out.println("Encrypted file: "
                                + encryptedOutput.getAbsolutePath());

                       // System.out.println("ZIP saved: " + output.getAbsolutePath());
                    }
                    catch (IOException | GeneralSecurityException e) {
                        System.out.println("Archive error: " + e.getMessage());
                    }

                    finally {
                        try {
                            Files.deleteIfExists(output.toPath());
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
}