package com.inttra.mercury.excel.impl;

import com.inttra.mercury.security.CSVInjectionHandler;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.StreamingOutput;
import java.beans.PropertyDescriptor;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.util.List;

import static com.inttra.mercury.excel.impl.Constants.DEFAULT_DATE_FORMATTER;
import static com.inttra.mercury.excel.impl.ExcelSheetHeaderHelper.addGroupedHeaders;
import static com.inttra.mercury.excel.impl.ExcelSheetHeaderHelper.addHeader;

/**
 * Uses Apache POI SXSSFWorkbook - Implementation of the workbook.
 * This implementation is memory optimized, but need physical file temp location to store the file during creation.
 * Only 100 rows (Default settings) are present in memory, reset of the rows are flushed to disk.
 * This is forward only implementation. Once flushed to disk, the rows cannot be retrieved or modified.
 * Custom temp location is configured refer ReportEngineAppModule.java for Temp file settings.
 *
 * Note: Make sure to invoke ExcelWriter.close at the end of the retrieval.
 */
@Slf4j
public class ExcelWriter implements AutoCloseable {

    private Workbook _workBook;

    public ExcelWriter() {
        this._workBook = new SXSSFWorkbook();
    }

    /**
     * Write Result Sheets to Excel WorkBook.
     * @param resultSheets
     */
    public void writeToSheets(List<ResultSheet> resultSheets) {
        resultSheets.stream().forEach(resultSheet -> writeToSheet(resultSheet));
    }

    /**
     * Write to individual Sheets
     * @param resultSheet
     */
    public void writeToSheet(ResultSheet resultSheet) {

        try {
            if(this._workBook == null) {
                this._workBook = new SXSSFWorkbook();
            }
            writeToSheet(this._workBook, resultSheet);
        }
        catch (Exception ex) {
            throw new RuntimeException("Error while generating excel workbook", ex);
        }
    }

    /**
     * Get the workbook as ByteArray
     * @return
     * @throws Exception
     */
    public byte[] getWorkBook() throws Exception {
        if(this._workBook != null) {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            this._workBook.write(byteArrayOutputStream);
            // close the workbook after reading.
            this._workBook.close();
            this._workBook = null;
            return byteArrayOutputStream.toByteArray();
        }
        return null;
    }

    /**
     * Get the Workbook as Streaming output.
     * @return
     */
    public StreamingOutput getWorkBookAsStreaming() {
        return new StreamingOutput() {
            @Override
            public void write(OutputStream output) throws IOException, WebApplicationException {
                if(_workBook != null) {
                    _workBook.write(output);
                    // close the workbook after reading.
                    _workBook.close();
                    _workBook = null;
                }
            }
        };
    }


    private void writeToSheet(Workbook workbook, ResultSheet resultSheet) {
        try {

            Sheet sheet = workbook.getSheet(resultSheet.getName());
            if(sheet == null) {
                sheet = workbook.createSheet(resultSheet.getName());
            }

            if(resultSheet.isAddHeaders()) {
                int headerRowsAdded = addGroupedHeaders(resultSheet.getHeaderClass(), sheet);
                addHeader(resultSheet.getHeaderClass(), sheet, headerRowsAdded);
            }
            Row row = null;
            Cell cell = null;
            int rowIndex = resultSheet.getRowsOffSet();
            for (Object object : resultSheet.getResults()) {
                row = sheet.createRow(rowIndex++);

                for (Field field : object.getClass().getDeclaredFields()) {
                    Column columnAnnotation = field.getAnnotation(Column.class);
                    if(columnAnnotation != null) {
                        Object value = new PropertyDescriptor(field.getName(), field.getDeclaringClass()).getReadMethod().invoke(object);
                        cell = row.createCell(columnAnnotation.index());
                        setCellValue(cell, value);
                    }
                }
            }
        }
        catch (Exception ex) {
            throw new RuntimeException("Error while writing to excel sheet" + resultSheet.getName(), ex );
        }
    }

    private void setCellValue(Cell cell, Object value) {
        if (value != null) {
            if (value instanceof String) {
                cell.setCellValue(CSVInjectionHandler.escapeValue((String) value));
            } else if (value instanceof Double) {
                cell.setCellValue((Double) value);
            } else if (value instanceof Integer) {
                cell.setCellValue((Integer) value);
            } else if (value instanceof java.util.Date) {
                cell.setCellValue(DEFAULT_DATE_FORMATTER.format((java.util.Date) value));
            } else if (value instanceof Boolean) {
                cell.setCellValue((Boolean) value);
            } else if (value instanceof Enum) {
                cell.setCellValue(((Enum<?>) value).name());
            }
        }
    }

    @Override
    public void close() throws Exception {
        if(this._workBook != null) {
            this._workBook.close();
        }
    }
}
