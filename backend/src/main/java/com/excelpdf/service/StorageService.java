package com.excelpdf.service;

import com.excelpdf.config.AppProperties;
import com.excelpdf.util.FileSecurityUtils;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class StorageService {

    private final Path uploadDir;
    private final Path outputDir;
    private final Path tempDir;

    public StorageService(AppProperties appProperties) {
        this.uploadDir = Paths.get(appProperties.getStorage().getUploadDir()).toAbsolutePath().normalize();
        this.outputDir = Paths.get(appProperties.getStorage().getOutputDir()).toAbsolutePath().normalize();
        this.tempDir = Paths.get(appProperties.getStorage().getTempDir()).toAbsolutePath().normalize();
    }

    @PostConstruct
    public void initDirectories() throws IOException {
        Files.createDirectories(uploadDir);
        Files.createDirectories(outputDir);
        Files.createDirectories(tempDir);
    }

    public Path getUploadDir() {
        return uploadDir;
    }

    public Path getOutputDir() {
        return outputDir;
    }

    public Path getTempDir() {
        return tempDir;
    }

    public Path resolveUploadFile(String storedFilename) {
        return FileSecurityUtils.resolveSafeChildPath(uploadDir, storedFilename);
    }

    public Path resolveOutputFile(String storedFilename) {
        return FileSecurityUtils.resolveSafeChildPath(outputDir, storedFilename);
    }

    public Path createIsolatedTempDir(String prefix) throws IOException {
        Files.createDirectories(tempDir);
        return Files.createDirectory(tempDir.resolve(prefix + "-" + UUID.randomUUID()));
    }
}
