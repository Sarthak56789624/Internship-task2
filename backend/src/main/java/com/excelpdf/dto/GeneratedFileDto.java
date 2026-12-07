package com.excelpdf.dto;

public record GeneratedFileDto(
        String sheetName,
        String filename,
        String storedFilename,
        Long fileSize,
        Integer pageCount,
        String previewUrl,
        String downloadUrl
) {
}
