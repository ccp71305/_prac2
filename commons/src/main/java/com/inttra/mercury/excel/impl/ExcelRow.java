package com.inttra.mercury.excel.impl;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Data
public class ExcelRow {

    List<Cell> cells;

    private int rowNumber;

    public void addCell(String cellReference, String value) {
        if(cells == null) {
            this.cells = new ArrayList<>();
        }
        this.cells.add(Cell.builder().cellReference(cellReference).value(value).build());
    }
}
