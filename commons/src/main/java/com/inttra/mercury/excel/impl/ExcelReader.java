package com.inttra.mercury.excel.impl;

import lombok.extern.slf4j.Slf4j;
import org.apache.poi.openxml4j.exceptions.InvalidFormatException;
import org.apache.poi.openxml4j.exceptions.OpenXML4JException;
import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.openxml4j.opc.PackageAccess;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.util.XMLHelper;
import org.apache.poi.xssf.eventusermodel.ReadOnlySharedStringsTable;
import org.apache.poi.xssf.eventusermodel.XSSFReader;
import org.apache.poi.xssf.eventusermodel.XSSFSheetXMLHandler;
import org.apache.poi.xssf.model.StylesTable;
import org.xml.sax.ContentHandler;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.XMLReader;

import javax.xml.parsers.ParserConfigurationException;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.function.Consumer;

/**
 *  Excel Reader Implementation -
 *  This class handles streaming processing of excel sheets using XSSFSheetXMLHandler implementation.
 *  This allows to build process huge files without needing large amounts of main memory
 *  It provides capability to process Rows individually using the provided Consumer Function.
 */

@Slf4j
public class ExcelReader implements AutoCloseable{

    private File _excelFile;
    private StylesTable styles;
    private XSSFReader xssfReader;
    private ReadOnlySharedStringsTable strings;


    private ExcelReader(File excelFile) throws OpenXML4JException, IOException, SAXException {
        this._excelFile = excelFile;
        init();
    }

    /**
     * Static Method to get new instance of the Excel Reader.
     *  Note: use this method with try-with-resources block so Autocloseable can be invoked when the scope ends
     * @param excelFile
     * @return
     * @throws OpenXML4JException
     * @throws IOException
     * @throws SAXException
     */
    public static ExcelReader getNewInstance(File excelFile) throws OpenXML4JException, IOException, SAXException {
        return new ExcelReader(excelFile);
    }

    private void init() throws OpenXML4JException, IOException, SAXException {
        OPCPackage xlsxPackage = OPCPackage.open(_excelFile, PackageAccess.READ);
        strings = new ReadOnlySharedStringsTable(xlsxPackage);
        xssfReader = new XSSFReader(xlsxPackage);
        styles = xssfReader.getStylesTable();
    }

    /**
     * Process Sheet. -  This method when invoked with Sheet name and Consumer
     *  (for ExcelRow) would parse each row and one reading a row is completed, submits the parsed row to the consumer
     * @param sheetName
     * @param rowConsumer
     * @throws IOException
     * @throws InvalidFormatException
     * @throws SAXException
     */
    public void processSheet(String sheetName, Consumer<ExcelRow> rowConsumer) throws IOException, InvalidFormatException, SAXException {
        XSSFReader.SheetIterator iter = (XSSFReader.SheetIterator) xssfReader.getSheetsData();
        boolean sheetFound = false;
        while(iter.hasNext()) {
            try(InputStream sheetStream = iter.next()) {
                if(iter.getSheetName().equals(sheetName)) {
                    sheetFound = true;
                    process(sheetStream, rowConsumer);
                }
            }
        }

        if(!sheetFound) {
            throw new IllegalArgumentException("Given sheet does not exist in the file ");
        }
    }

    private void process(InputStream sheetInputStream, Consumer<ExcelRow> excelRowConsumer) throws IOException, SAXException {
        try {
            XMLReader sheetParser = XMLHelper.newXMLReader();
            ContentHandler handler = new XSSFSheetXMLHandler(
                    styles, null, strings, new ExcelSheetHandler(excelRowConsumer), new DataFormatter(false), false);
            sheetParser.setContentHandler(handler);
            sheetParser.parse(new InputSource(sheetInputStream));
        } catch(ParserConfigurationException e) {
            throw new RuntimeException("SAX parser appears to be broken - " + e.getMessage());
        }
    }

    @Override
    public void close() throws Exception {
        this.strings = null;
        this.xssfReader = null;
        this.styles = null;
        this._excelFile = null;
    }
}
