package com.inttra.mercury.excel.config;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExcelConfiguration {

    @Valid
    @NotNull
    private String tempFileStorageLocation;

    @Builder.Default
    private int deleteTempFileAfterIntervalInSeconds = 600;

    @Builder.Default
    private int tempFileProcessorInvocationInMinutes = 60;
}
