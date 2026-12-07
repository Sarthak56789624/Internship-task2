package com.excelpdf.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ConversionResponse(
        Long conversionId,
        Long fileId,
        String originalFilename,
        String outputFilename,
        String pageSize,
        String orientation,
        String marginPreset,
        String selectedSheets,
        String scalingOption,
        String outputMode,
        String conversionStatus,
        LocalDateTime conversionDate,
        Long conversionDurationMs,
        Long outputFileSize,
        Integer pageCount,
        String errorMessage,
        List<GeneratedFileDto> generatedFiles,
        String previewUrl,
        String downloadUrl
) {
}
