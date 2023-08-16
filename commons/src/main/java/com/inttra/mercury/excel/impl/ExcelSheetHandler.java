package com.inttra.mercury.excel.impl;

import lombok.extern.slf4j.Slf4j;
import org.apache.poi.xssf.eventusermodel.XSSFSheetXMLHandler;
import org.apache.poi.xssf.usermodel.XSSFComment;

import java.util.function.Consumer;

@Slf4j
public class ExcelSheetHandler implements XSSFSheetXMLHandler.SheetContentsHandler {

    private ExcelRow _row;
    private Consumer<ExcelRow> _rowConsumer;

    public ExcelSheetHandler(Consumer<ExcelRow> rowConsumer) {
        this._rowConsumer = rowConsumer;
    }

    @Override
    public void startRow(int rowNum) {
        this._row = ExcelRow.builder().rowNumber(rowNum).build();
    }

    @Override
    public void endRow(int rowNum) {
        this._rowConsumer.accept(this._row);
    }

    @Override
    public void cell(String cellReference, String formattedValue, XSSFComment comment) {
        this._row.addCell(cellReference, formattedValue);
    }
}
