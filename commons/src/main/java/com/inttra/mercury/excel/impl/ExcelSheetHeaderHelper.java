package com.inttra.mercury.excel.impl;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellAddress;
import org.apache.poi.ss.util.CellRangeAddress;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.inttra.mercury.excel.impl.Constants.EXCEL_HEADER_FONT_SIZE;
import static com.inttra.mercury.excel.impl.Constants.EXCEL_HEADER_FONT_STYLE;
import static org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND;

public class ExcelSheetHeaderHelper {

    private static final int MAX_HEADERS_ALLOWED = 5;

    public static void addHeader(Class<?> headerClass, Sheet workSheet, int nextHeaderRow) {
        if (headerClass != null) {
            Field[] fields =  headerClass.getDeclaredFields();
            if(fields != null && fields.length > 0 && Arrays.stream(fields).anyMatch(field -> field.getAnnotation(Column.class) != null)) {
                Row headerRow = workSheet.createRow(nextHeaderRow); // header row.
                Cell cell;
                for (Field field : fields) {
                    Column columnAnnotation = field.getAnnotation(Column.class);
                    if(columnAnnotation != null) {
                        cell = headerRow.createCell(columnAnnotation.index());
                        cell.setCellValue(columnAnnotation.header());
                        cell.setCellStyle(getHeaderCellStyle(workSheet.getWorkbook()));
                        workSheet.setColumnWidth(columnAnnotation.index(), calculateColumnWidth(columnAnnotation.columnWidth()));
                    }
                }
            }
        }
    }

    public static int addGroupedHeaders(Class<?> headerClass, Sheet sheet) {
        int groupedHeaderRowsAdded = 0;
        if (headerClass != null) {
            GroupHeaders grpHeadersAnnotation = headerClass.getAnnotation(GroupHeaders.class);
            if (grpHeadersAnnotation != null && grpHeadersAnnotation.value() != null && grpHeadersAnnotation.value().length > 0) {
                Row headerRow = null;
                for (int headerIndex = 0; headerIndex < MAX_HEADERS_ALLOWED; headerIndex++) {
                    int finalHeaderIndex = headerIndex;
                    List<GroupHeader> groupHeaderList = Arrays.stream(grpHeadersAnnotation.value())
                            .filter(Objects::nonNull)
                            .filter(annotation -> annotation.rowIndex() == finalHeaderIndex)
                            .collect(Collectors.toList());

                    if (groupHeaderList != null && !groupHeaderList.isEmpty()) {
                        headerRow = sheet.createRow(headerIndex);
                        groupedHeaderRowsAdded++;
                        for (GroupHeader grpHeader : groupHeaderList) {
                            CellRangeAddress cellAddresses = CellRangeAddress.valueOf(String.format("%s:%s", grpHeader.mergeCellsStartAt(), grpHeader.mergeCellsEndAt()));
                            Iterator<CellAddress> cellAddIterator = cellAddresses.iterator();
                            boolean firstCell = true;
                            while (cellAddIterator.hasNext()) {
                                CellAddress cellAddress = cellAddIterator.next();
                                Cell cell = headerRow.createCell(cellAddress.getColumn());
                                cell.setCellStyle(getGroupedHeaderCellStyle(sheet.getWorkbook()));
                                if (firstCell) {
                                    cell.setCellValue(grpHeader.title());
                                    firstCell = false;
                                }
                            }
                            if (grpHeader.mergeCells()) {
                                sheet.addMergedRegion(cellAddresses);
                            }
                        }
                    }
                    else {
                        break;
                    }
                }
            }
        }
        return groupedHeaderRowsAdded;
    }

    private static CellStyle getHeaderCellStyle(Workbook wb) {
        CellStyle headerCellStyle = wb.createCellStyle();
        headerCellStyle = wb.createCellStyle();
        headerCellStyle.setAlignment(HorizontalAlignment.CENTER);
        headerCellStyle.setFillBackgroundColor(IndexedColors.DARK_BLUE.getIndex());
        headerCellStyle.setFillPattern(SOLID_FOREGROUND);
        Font font= wb.createFont();
        font.setFontHeightInPoints(EXCEL_HEADER_FONT_SIZE);
        font.setFontName(EXCEL_HEADER_FONT_STYLE);
        font.setColor(IndexedColors.WHITE.getIndex());
        font.setBold(true);
        font.setItalic(false);
        headerCellStyle.setFont(font);
        return headerCellStyle;
    }

    private static CellStyle getGroupedHeaderCellStyle(Workbook wb) {
        CellStyle headerCellStyle = wb.createCellStyle();
        headerCellStyle = wb.createCellStyle();
        headerCellStyle.setAlignment(HorizontalAlignment.LEFT);
        headerCellStyle.setFillBackgroundColor(IndexedColors.DARK_BLUE.getIndex());
        headerCellStyle.setFillPattern(SOLID_FOREGROUND);
        Font font= wb.createFont();
        font.setFontHeightInPoints(EXCEL_HEADER_FONT_SIZE);
        font.setFontName(EXCEL_HEADER_FONT_STYLE);
        font.setColor(IndexedColors.WHITE.getIndex());
        font.setBold(true);
        font.setItalic(false);
        headerCellStyle.setFont(font);
        return headerCellStyle;
    }

    /**
     * Width of the column is set in the multiples of 256.
     * Refer sheet.setColumnWidth(int columnIndex, int width); documentation
     * @param columnWidthInCharacters
     * @return
     */
    private static int calculateColumnWidth(int columnWidthInCharacters) {
        return columnWidthInCharacters * 256;
    }
}
