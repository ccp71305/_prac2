package com.inttra.mercury.excel.impl;

import com.google.common.base.Strings;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Data
public class Cell {

    private String cellReference;

    private String value;

    public boolean isEmptyCell() {
        return Strings.isNullOrEmpty(value);
    }
}
