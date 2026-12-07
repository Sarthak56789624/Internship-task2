package com.excelpdf.dto;

import java.util.List;

public record WorkbookInfoResponse(
        Long fileId,
        String originalFilename,
        Long fileSize,
        String fileType,
        int sheetCount,
        int nonEmptySheetCount,
        boolean emptyWorkbook,
        List<SheetInfoDto> sheets
) {
}
