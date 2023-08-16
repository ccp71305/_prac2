package com.inttra.mercury.excel.temp;

import com.google.inject.Inject;
import com.inttra.mercury.excel.config.ExcelConfiguration;
import com.inttra.mercury.listener.Listener;
import lombok.extern.slf4j.Slf4j;

import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.stream.Stream;

import static org.apache.poi.util.DefaultTempFileCreationStrategy.POIFILES;

/**
 *  Purge processor for temp files generated during Apache POI SXSSFWorkbook implementation.
 *  Although the temp files generated has an option to mark file as 'DeleteOnExit'. The actual temp file delete occurs
 *  only on JVM exit. ie., Application end or server reboot. This can flood the temp location.
 *  Hence there is a need for custom temp file purge process.
 *  The process will be invoked at regular interval and deletes the files based on the lastModifiedTime on the file.
 */
@Slf4j
public class TempFilesPurgeProcessor implements Listener {

    private volatile boolean interrupted = false;
    private ExcelConfiguration config;


    @Inject
    public TempFilesPurgeProcessor(ExcelConfiguration config) {
        this.config = config;
    }

    /**
     * Start the listener
     */
    @Override
    public void startup() {
        try {
            if (!isStop()) {
                Path tempFolderLocation = getPOITempFilesLocation();
                log.info("TempFile Purge processing: " + tempFolderLocation.toString());
                try(Stream<Path> filePaths = Files.walk(tempFolderLocation)) {
                    filePaths.forEach(filePath -> {
                        deleteFileIfEligible(filePath);
                    });
                    filePaths.close();
                }
            }
        }
        catch (Exception ex) {
            log.error("Exception during purging temp files.", ex);
        }
    }

    /**
     * Shutdown the listener
     */
    @Override
    public void shutdown() {
        interrupted = true;
    }

    private boolean isStop() {
        return Thread.currentThread().isInterrupted() || interrupted;
    }

    private Path getPOITempFilesLocation() {
        String fileSeparator = FileSystems.getDefault().getSeparator();
        String pathStr = config.getTempFileStorageLocation().endsWith(fileSeparator) ? config.getTempFileStorageLocation() : config.getTempFileStorageLocation() + fileSeparator;
        pathStr = pathStr + fileSeparator + POIFILES;
        return Paths.get(pathStr);
    }

    private void deleteFileIfEligible(Path filePath) {
        try {
            if (filePath.toFile().isDirectory()) {
                return;
            }
            FileTime lastModifiedTime = Files.getLastModifiedTime(filePath);
            if (lastModifiedTime != null) {
                long secondsSinceLastModified = Duration.between(lastModifiedTime.toInstant(), Instant.now()).toSeconds();
                if (secondsSinceLastModified > config.getDeleteTempFileAfterIntervalInSeconds()) {
                   Files.deleteIfExists(filePath);
                }
            }
        }
        catch (Exception ex) {
            // ignore of file cannot be deleted. Could be because file is actual in use.
        }
    }
}
