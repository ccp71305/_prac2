package com.inttra.mercury.excel.module;

import com.google.inject.AbstractModule;
import com.google.inject.Injector;
import com.inttra.mercury.excel.config.ExcelConfiguration;
import com.inttra.mercury.excel.temp.InttraTempFileCreationStrategy;
import com.inttra.mercury.excel.temp.TempFilesPurgeProcessor;
import com.inttra.mercury.listener.FixedDelayListenerManager;
import com.inttra.mercury.util.ResourceHelper;
import io.dropwizard.core.setup.Environment;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.util.DefaultTempFileCreationStrategy;
import org.apache.poi.util.TempFile;

import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

import static org.apache.poi.util.DefaultTempFileCreationStrategy.POIFILES;

@Slf4j
public class ExcelModule extends AbstractModule {
    /**
     * Configures a {@link Binder} via the exposed methods.
     */

    private final String OPEN_SANS_FONT_FILE_PATH = "fonts/OpenSans-VariableFont.ttf";
    private ExcelConfiguration excelConfiguration;
    private Environment environment;

    public ExcelModule(ExcelConfiguration excelConfiguration, Environment environment) {
        this.excelConfiguration = excelConfiguration;
        this.environment = environment;
    }

    @Override
    protected void configure() {

        bind(ExcelConfiguration.class).toInstance(excelConfiguration);

        configureCustomFonts();

        // Apache POI SXSSFWorkbook - Temp file settings.
        TempFile.setTempFileCreationStrategy(new InttraTempFileCreationStrategy(new File(excelConfiguration.getTempFileStorageLocation(), POIFILES)));
        try {
            TempFile.createTempDirectory(excelConfiguration.getTempFileStorageLocation());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void configureCustomFonts() {
        try {

            GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
            ge.registerFont(Font.createFont(Font.TRUETYPE_FONT, ResourceHelper.getResource(OPEN_SANS_FONT_FILE_PATH)));

            for (Font availableFont : ge.getAllFonts()) {
                log.info("Available Font:" + availableFont.getFamily());
            }
        }
        catch (Exception ex) {
            log.error("Error While Registering custom fonts", ex);
            throw new RuntimeException("Error While Registering Fonts", ex);
        }
    }

    public static void startTempFilePurgeProcessor(ExcelConfiguration configuration, Environment environment, Injector injector) {
        final FixedDelayListenerManager listenerManager =
                new FixedDelayListenerManager(injector.getInstance(TempFilesPurgeProcessor.class), configuration.getTempFileProcessorInvocationInMinutes(), TimeUnit.MINUTES);
        environment.lifecycle().manage(listenerManager);
    }
}
