package com.excelpdf.dto;

import java.time.LocalDateTime;

public record FileUploadResponse(
        Long fileId,
        String originalFilename,
        Long fileSize,
        String fileType,
        LocalDateTime uploadDate
) {
}
