package ca.wlu.cp460a;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class ZipCreator {
    public static void createZip(File[] files, File outputZip) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(outputZip.toPath()))) {
            for (File file : files) {
                if (!file.isFile()) continue;

                zip.putNextEntry(new ZipEntry(file.getName()));
                Files.copy(file.toPath(), zip);
                zip.closeEntry();
            }
        }
    }
}
