package com.inttra.mercury.excel.temp;

import org.apache.poi.util.RandomSingleton;
import org.apache.poi.util.TempFileCreationStrategy;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

public class InttraTempFileCreationStrategy implements TempFileCreationStrategy {
    public static final String POIFILES = "poifiles";
    public static final String DELETE_FILES_ON_EXIT = "poi.delete.tmp.files.on.exit";
    private File dir;

    public InttraTempFileCreationStrategy() {
        this((File)null);
    }

    public InttraTempFileCreationStrategy(File dir) {
        this.dir = dir;
    }

    private void createPOIFilesDirectory() throws IOException {
        if (this.dir == null) {
            String tmpDir = System.getProperty("java.io.tmpdir");
            if (tmpDir == null) {
                throw new IOException("Systems temporary directory not defined - set the -Djava.io.tmpdir jvm property!");
            }

            this.dir = new File(tmpDir, "poifiles");
        }

        this.createTempDirectory(this.dir);
    }

    private synchronized void createTempDirectory(File directory) throws IOException {
        boolean dirExists = directory.exists() || directory.mkdirs();
        if (!dirExists) {
            throw new IOException("Could not create temporary directory '" + directory + "'");
        } else if (!directory.isDirectory()) {
            throw new IOException("Could not create temporary directory. '" + directory + "' exists but is not a directory.");
        }
    }

    public File createTempFile(String prefix, String suffix) throws IOException {
        this.createPOIFilesDirectory();
        File newFile = Files.createTempFile(this.dir.toPath(), prefix, suffix).toFile();
        if (System.getProperty("poi.delete.tmp.files.on.exit") != null) {
            newFile.deleteOnExit();
        }

        return newFile;
    }

    public File createTempDirectory(String prefix) throws IOException {
        this.createPOIFilesDirectory();
        long n = RandomSingleton.getInstance().nextLong();
        File newDirectory = new File(this.dir, prefix + Long.toString(n));
        this.createTempDirectory(newDirectory);
        newDirectory.deleteOnExit();
        return newDirectory;
    }
}

