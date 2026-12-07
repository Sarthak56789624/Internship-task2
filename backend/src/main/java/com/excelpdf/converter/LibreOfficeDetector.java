package com.excelpdf.converter;

import com.excelpdf.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Component
public class LibreOfficeDetector {

    private static final Logger log = LoggerFactory.getLogger(LibreOfficeDetector.class);

    private final AppProperties appProperties;

    public LibreOfficeDetector(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public Optional<Path> detectExecutable() {
        String configured = appProperties.getLibreoffice().getExecutablePath();
        if (configured != null && !configured.isBlank()) {
            Path configuredPath = Paths.get(configured.trim());
            if (isUsableExecutable(configuredPath)) {
                return Optional.of(configuredPath);
            }
            log.warn("Configured LibreOffice path does not exist or is not executable: {}", configured);
            return Optional.empty();
        }

        for (Path candidate : getCandidatePaths()) {
            if (isUsableExecutable(candidate)) {
                log.debug("Detected LibreOffice executable at {}", candidate);
                return Optional.of(candidate);
            }
        }

        Optional<Path> fromPath = findInSystemPath();
        fromPath.ifPresent(path -> log.debug("Detected LibreOffice executable on PATH: {}", path));
        return fromPath;
    }

    public Optional<String> detectVersion(Path executable) {
        if (executable == null || !isUsableExecutable(executable)) {
            return Optional.empty();
        }
        Process process = null;
        try {
            ProcessBuilder pb = new ProcessBuilder(executable.toAbsolutePath().toString(), "--version");
            pb.redirectErrorStream(true);
            process = pb.start();
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!output.isEmpty()) output.append(' ');
                    output.append(line.trim());
                }
            }
            boolean finished = process.waitFor(5, TimeUnit.SECONDS);
            if (finished && process.exitValue() == 0 && !output.isEmpty()) {
                return Optional.of(output.toString().trim());
            }
        } catch (Exception ex) {
            log.debug("Failed to query LibreOffice version: {}", ex.getMessage());
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
        }
        return Optional.empty();
    }

    public String getOperatingSystemName() {
        return System.getProperty("os.name", "Unknown");
    }

    private List<Path> getCandidatePaths() {
        String os = getOperatingSystemName().toLowerCase(Locale.ROOT);
        List<Path> candidates = new ArrayList<>();

        if (os.contains("win")) {
            candidates.add(Paths.get("C:\\Program Files\\LibreOffice\\program\\soffice.exe"));
            candidates.add(Paths.get("C:\\Program Files (x86)\\LibreOffice\\program\\soffice.exe"));
            String localAppData = System.getenv("LOCALAPPDATA");
            if (localAppData != null && !localAppData.isBlank()) {
                candidates.add(Paths.get(localAppData, "Programs", "LibreOffice", "program", "soffice.exe"));
            }
            String programFiles = System.getenv("ProgramFiles");
            if (programFiles != null && !programFiles.isBlank()) {
                candidates.add(Paths.get(programFiles, "LibreOffice", "program", "soffice.exe"));
            }
        } else if (os.contains("mac")) {
            candidates.add(Paths.get("/Applications/LibreOffice.app/Contents/MacOS/soffice"));
            String userHome = System.getProperty("user.home", "");
            if (!userHome.isBlank()) {
                candidates.add(Paths.get(userHome, "Applications", "LibreOffice.app", "Contents", "MacOS", "soffice"));
            }
            candidates.add(Paths.get("/opt/homebrew/bin/soffice"));
            candidates.add(Paths.get("/usr/local/bin/soffice"));
        } else {
            candidates.add(Paths.get("/usr/bin/soffice"));
            candidates.add(Paths.get("/usr/local/bin/soffice"));
            candidates.add(Paths.get("/usr/lib/libreoffice/program/soffice"));
            candidates.add(Paths.get("/usr/lib64/libreoffice/program/soffice"));
            candidates.add(Paths.get("/snap/bin/libreoffice"));
            candidates.add(Paths.get("/opt/libreoffice/program/soffice"));
        }

        return candidates;
    }

    private Optional<Path> findInSystemPath() {
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null || pathEnv.isBlank()) {
            return Optional.empty();
        }
        boolean isWindows = getOperatingSystemName().toLowerCase(Locale.ROOT).contains("win");
        List<String> binaryNames = isWindows
                ? List.of("soffice.exe", "soffice.com", "libreoffice.exe")
                : List.of("soffice", "libreoffice");

        for (String dir : pathEnv.split(File.pathSeparator)) {
            if (dir == null || dir.isBlank()) continue;
            for (String bin : binaryNames) {
                Path candidate = Paths.get(dir.trim(), bin);
                if (isUsableExecutable(candidate)) {
                    return Optional.of(candidate);
                }
            }
        }
        return Optional.empty();
    }

    private boolean isUsableExecutable(Path path) {
        try {
            return path != null && Files.exists(path) && Files.isRegularFile(path);
        } catch (Exception ex) {
            return false;
        }
    }
}
