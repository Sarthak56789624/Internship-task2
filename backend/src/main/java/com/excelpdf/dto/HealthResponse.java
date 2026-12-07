package com.excelpdf.dto;

import java.time.Instant;

public record HealthResponse(
        String status,
        boolean databaseConnected,
        boolean libreOfficeAvailable,
        String libreOfficePath,
        String libreOfficeVersion,
        String operatingSystem,
        Instant timestamp
) {
}
