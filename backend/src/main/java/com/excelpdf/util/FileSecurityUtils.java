package com.excelpdf.util;

import com.excelpdf.exception.InvalidFileException;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public final class FileSecurityUtils {

    public static final Set<String> ALLOWED_EXTENSIONS = Set.of("xlsx", "xls", "xlsm", "csv");

    private FileSecurityUtils() {
    }

    public static String sanitizeDisplayFilename(String rawFilename) {
        if (rawFilename == null || rawFilename.isBlank()) {
            return "spreadsheet";
        }
        String normalized = rawFilename.replace('\\', '/');
        int lastSlash = normalized.lastIndexOf('/');
        String baseName = lastSlash >= 0 ? normalized.substring(lastSlash + 1) : normalized;
        String cleaned = baseName.replaceAll("[\\p{Cntrl}<>:\"|?*]", "_").trim();
        return cleaned.isEmpty() ? "spreadsheet" : cleaned;
    }

    public static String extractAndValidateExtension(String filename) {
        String safeName = sanitizeDisplayFilename(filename);
        int dotIndex = safeName.lastIndexOf('.');
        if (dotIndex <= 0 || dotIndex == safeName.length() - 1) {
            throw new InvalidFileException("File must have a valid extension (.xlsx, .xls, .xlsm, or .csv).");
        }
        String ext = safeName.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new InvalidFileException("Unsupported file format '." + ext + "'. Allowed formats: .xlsx, .xls, .xlsm, .csv");
        }
        return ext;
    }

    public static String generateStoredFilename(String extension) {
        return UUID.randomUUID() + "." + extension.toLowerCase(Locale.ROOT);
    }

    public static String stripExtension(String filename) {
        String safe = sanitizeDisplayFilename(filename);
        int dotIndex = safe.lastIndexOf('.');
        return dotIndex > 0 ? safe.substring(0, dotIndex) : safe;
    }

    public static String sanitizePdfBaseName(String name) {
        String stripped = stripExtension(name);
        String cleaned = stripped.replaceAll("[^a-zA-Z0-9._\\- ]", "_").trim();
        return cleaned.isEmpty() ? "converted" : cleaned;
    }

    public static Path resolveSafeChildPath(Path baseDirectory, String childName) {
        if (childName == null || childName.isBlank()) {
            throw new InvalidFileException("Invalid file path.");
        }
        Path baseNormalized = baseDirectory.toAbsolutePath().normalize();
        Path resolved = baseNormalized.resolve(childName).normalize();
        if (!resolved.startsWith(baseNormalized)) {
            throw new InvalidFileException("Access denied: invalid path traversal detected.");
        }
        return resolved;
    }
}
