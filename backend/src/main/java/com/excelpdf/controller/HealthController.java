package com.excelpdf.controller;

import com.excelpdf.converter.LibreOfficeDetector;
import com.excelpdf.dto.HealthResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.nio.file.Path;
import java.sql.Connection;
import java.time.Instant;
import java.util.Optional;

@RestController
@RequestMapping("/api")
public class HealthController {

    private final LibreOfficeDetector libreOfficeDetector;
    private final DataSource dataSource;

    public HealthController(LibreOfficeDetector libreOfficeDetector, DataSource dataSource) {
        this.libreOfficeDetector = libreOfficeDetector;
        this.dataSource = dataSource;
    }

    @GetMapping("/health")
    public ResponseEntity<HealthResponse> health() {
        boolean dbConnected = checkDatabase();
        Optional<Path> sofficePath = libreOfficeDetector.detectExecutable();
        boolean loAvailable = sofficePath.isPresent();
        String loPathStr = sofficePath.map(p -> p.toAbsolutePath().toString()).orElse(null);
        String loVersion = sofficePath.flatMap(libreOfficeDetector::detectVersion).orElse(null);

        HealthResponse response = new HealthResponse(
                dbConnected ? "UP" : "DEGRADED",
                dbConnected,
                loAvailable,
                loPathStr,
                loVersion,
                libreOfficeDetector.getOperatingSystemName(),
                Instant.now()
        );
        return ResponseEntity.ok(response);
    }

    private boolean checkDatabase() {
        try (Connection conn = dataSource.getConnection()) {
            return conn != null && conn.isValid(2);
        } catch (Exception ex) {
            return false;
        }
    }
}
