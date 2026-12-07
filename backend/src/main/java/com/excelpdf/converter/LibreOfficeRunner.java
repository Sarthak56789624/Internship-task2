package com.excelpdf.converter;

import com.excelpdf.config.AppProperties;
import com.excelpdf.exception.ConversionException;
import com.excelpdf.exception.ConversionTimeoutException;
import com.excelpdf.exception.LibreOfficeUnavailableException;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

@Component
public class LibreOfficeRunner {

    private static final Logger log = LoggerFactory.getLogger(LibreOfficeRunner.class);

    private final LibreOfficeDetector detector;
    private final AppProperties appProperties;
    private Semaphore concurrencyLimiter;

    public LibreOfficeRunner(LibreOfficeDetector detector, AppProperties appProperties) {
        this.detector = detector;
        this.appProperties = appProperties;
    }

    @PostConstruct
    void init() {
        int maxConcurrent = Math.max(1, appProperties.getLibreoffice().getMaxConcurrent());
        this.concurrencyLimiter = new Semaphore(maxConcurrent, true);
    }

    public Path convertWorkbookToPdf(Path inputWorkbook, Path outputDir, Path userProfileDir) {
        Path soffice = detector.detectExecutable().orElseThrow(() ->
                new LibreOfficeUnavailableException(
                        "LibreOffice executable (soffice) was not found. Please install LibreOffice or configure LIBREOFFICE_PATH."
                ));

        boolean acquired = false;
        try {
            concurrencyLimiter.acquire();
            acquired = true;

            Files.createDirectories(outputDir);
            Files.createDirectories(userProfileDir);

            // Retry once if LibreOffice returns exit code 81 (first-run profile restart) or transient Windows crash
            ConversionException lastFailure = null;
            for (int attempt = 1; attempt <= 2; attempt++) {
                try {
                    return executeSingleAttempt(soffice, inputWorkbook, outputDir, userProfileDir);
                } catch (ConversionTimeoutException | LibreOfficeUnavailableException ex) {
                    throw ex;
                } catch (ConversionException ex) {
                    lastFailure = ex;
                    if (attempt == 1) {
                        log.warn("LibreOffice attempt 1 failed ({}), retrying once with fresh workspace...", ex.getMessage());
                    }
                }
            }
            throw lastFailure;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ConversionException("PDF conversion was interrupted.", ex);
        } catch (ConversionException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ConversionException("Failed to execute LibreOffice headless conversion: " + ex.getMessage(), ex);
        } finally {
            if (acquired) {
                concurrencyLimiter.release();
            }
        }
    }

    private Path executeSingleAttempt(Path soffice, Path inputWorkbook, Path outputDir, Path userProfileDir) throws Exception {
        Process process = null;
        try {
            String userProfileUri = userProfileDir.toAbsolutePath().normalize().toUri().toString();
            List<String> command = List.of(
                    soffice.toAbsolutePath().toString(),
                    "--headless",
                    "--invisible",
                    "--nologo",
                    "--nofirststartwizard",
                    "--norestore",
                    "--nolockcheck",
                    "--nodefault",
                    "-env:UserInstallation=" + userProfileUri,
                    "--convert-to", "pdf:calc_pdf_Export",
                    "--outdir", outputDir.toAbsolutePath().toString(),
                    inputWorkbook.toAbsolutePath().toString()
            );

            log.debug("Executing LibreOffice command: {}", String.join(" ", command));

            ProcessBuilder pb = new ProcessBuilder(command);
            pb.redirectErrorStream(true);
            process = pb.start();

            Process runningProcess = process;
            CompletableFuture<String> outputFuture = CompletableFuture.supplyAsync(() -> {
                StringBuilder sb = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(runningProcess.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (!sb.isEmpty()) sb.append('\n');
                        sb.append(line);
                    }
                } catch (IOException ignored) {
                }
                return sb.toString();
            });

            int timeoutSeconds = Math.max(10, appProperties.getLibreoffice().getTimeoutSeconds());
            boolean completed = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);

            if (!completed) {
                killProcessTree(process);
                throw new ConversionTimeoutException(
                        "LibreOffice PDF conversion timed out after " + timeoutSeconds + " seconds."
                );
            }

            String processOutput = "";
            try {
                processOutput = outputFuture.get(5, TimeUnit.SECONDS);
            } catch (Exception ignored) {
            }

            int exitCode = process.exitValue();
            if (exitCode != 0) {
                throw new ConversionException("LibreOffice exited with code " + exitCode + ": " + processOutput);
            }

            String baseName = stripExtension(inputWorkbook.getFileName().toString());
            Path expectedPdf = outputDir.resolve(baseName + ".pdf");
            if (!Files.exists(expectedPdf) || Files.size(expectedPdf) == 0) {
                throw new ConversionException("LibreOffice finished without producing a valid PDF file. Output: " + processOutput);
            }

            return expectedPdf;
        } finally {
            if (process != null && process.isAlive()) {
                killProcessTree(process);
            }
        }
    }

    private void killProcessTree(Process process) {
        try {
            process.descendants().forEach(ProcessHandle::destroyForcibly);
        } catch (Exception ignored) {
        }
        process.destroyForcibly();
    }

    private String stripExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        return idx > 0 ? filename.substring(0, idx) : filename;
    }
}
