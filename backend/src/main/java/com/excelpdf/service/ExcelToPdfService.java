package com.excelpdf.service;

import com.excelpdf.converter.LibreOfficeRunner;
import com.excelpdf.converter.WorkbookPreprocessor;
import com.excelpdf.dto.ConversionRequest;
import com.excelpdf.dto.ConversionResponse;
import com.excelpdf.dto.GeneratedFileDto;
import com.excelpdf.dto.WorkbookInfoResponse;
import com.excelpdf.entity.Conversion;
import com.excelpdf.entity.UploadedFile;
import com.excelpdf.exception.BadRequestException;
import com.excelpdf.exception.ConversionException;
import com.excelpdf.util.FileSecurityUtils;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
public class ExcelToPdfService {

    private static final Logger log = LoggerFactory.getLogger(ExcelToPdfService.class);

    private final ExcelUploadService uploadService;
    private final ExcelProcessingService processingService;
    private final StorageService storageService;
    private final WorkbookPreprocessor workbookPreprocessor;
    private final LibreOfficeRunner libreOfficeRunner;
    private final PdfService pdfService;
    private final ConversionHistoryService historyService;

    public ExcelToPdfService(
            ExcelUploadService uploadService,
            ExcelProcessingService processingService,
            StorageService storageService,
            WorkbookPreprocessor workbookPreprocessor,
            LibreOfficeRunner libreOfficeRunner,
            PdfService pdfService,
            ConversionHistoryService historyService
    ) {
        this.uploadService = uploadService;
        this.processingService = processingService;
        this.storageService = storageService;
        this.workbookPreprocessor = workbookPreprocessor;
        this.libreOfficeRunner = libreOfficeRunner;
        this.pdfService = pdfService;
        this.historyService = historyService;
    }

    public ConversionResponse convertToPdf(Long fileId, ConversionRequest request) {
        UploadedFile uploadedFile = uploadService.getUploadedFileOrThrow(fileId);
        Path sourcePath = storageService.resolveUploadFile(uploadedFile.getStoredFilename());
        if (!Files.exists(sourcePath)) {
            throw new ConversionException("Uploaded source file is missing from storage.");
        }

        List<String> targetSheets = resolveTargetSheets(fileId, request);
        String outputMode = "INDIVIDUAL".equalsIgnoreCase(request.getOutputMode()) ? "INDIVIDUAL" : "COMBINED";
        String baseDisplayName = FileSecurityUtils.sanitizePdfBaseName(uploadedFile.getOriginalFilename());

        Conversion conversion = new Conversion();
        conversion.setUploadedFile(uploadedFile);
        conversion.setPageSize(normalizeUpper(request.getPageSize(), "A4"));
        conversion.setOrientation(normalizeUpper(request.getOrientation(), "PORTRAIT"));
        conversion.setMarginPreset(normalizeUpper(request.getMarginPreset(), "NORMAL"));
        conversion.setSelectedSheets(String.join(", ", targetSheets));
        conversion.setScalingOption(normalizeUpper(request.getScalingOption(), "FIT_ALL_COLUMNS"));
        conversion.setOutputMode(outputMode);
        conversion.setConversionStatus("PROCESSING");
        conversion.setConversionDate(LocalDateTime.now());
        conversion = historyService.saveConversion(conversion);

        long startNanos = System.nanoTime();
        Path isolatedWorkDir = null;

        try {
            isolatedWorkDir = storageService.createIsolatedTempDir("conv-" + conversion.getId());

            if ("INDIVIDUAL".equals(outputMode) && targetSheets.size() > 1) {
                executeIndividualConversion(conversion, uploadedFile, sourcePath, targetSheets, request, baseDisplayName, isolatedWorkDir);
            } else {
                executeCombinedConversion(conversion, uploadedFile, sourcePath, targetSheets, request, baseDisplayName, isolatedWorkDir);
            }

            long durationMs = Math.max(1L, (System.nanoTime() - startNanos) / 1_000_000L);
            conversion.setConversionStatus("COMPLETED");
            conversion.setConversionDurationMs(durationMs);
            conversion.setErrorMessage(null);

            Conversion saved = historyService.saveConversion(conversion);
            log.info("Conversion id={} completed in {} ms (pages={}, size={} bytes)",
                    saved.getId(), durationMs, saved.getPageCount(), saved.getOutputFileSize());
            return historyService.toResponse(saved, uploadedFile);
        } catch (RuntimeException ex) {
            long durationMs = Math.max(1L, (System.nanoTime() - startNanos) / 1_000_000L);
            conversion.setConversionStatus("FAILED");
            conversion.setConversionDurationMs(durationMs);
            conversion.setErrorMessage(ex.getMessage());
            historyService.saveConversion(conversion);
            throw ex;
        } catch (Exception ex) {
            long durationMs = Math.max(1L, (System.nanoTime() - startNanos) / 1_000_000L);
            conversion.setConversionStatus("FAILED");
            conversion.setConversionDurationMs(durationMs);
            conversion.setErrorMessage(ex.getMessage());
            historyService.saveConversion(conversion);
            throw new ConversionException("Conversion failed: " + ex.getMessage(), ex);
        } finally {
            if (isolatedWorkDir != null) {
                FileUtils.deleteQuietly(isolatedWorkDir.toFile());
            }
        }
    }

    private void executeCombinedConversion(
            Conversion conversion,
            UploadedFile uploadedFile,
            Path sourcePath,
            List<String> targetSheets,
            ConversionRequest request,
            String baseDisplayName,
            Path workDir
    ) throws IOException {
        Path sheetPdf = renderSheetsToVerifiedPdf(
                sourcePath,
                uploadedFile.getFileType(),
                targetSheets,
                request,
                workDir.resolve("combined")
        );

        int pageCount = pdfService.inspectAndVerifyPdf(sheetPdf);
        String storedOutput = UUID.randomUUID() + ".pdf";
        Path finalOutput = storageService.resolveOutputFile(storedOutput);
        Files.copy(sheetPdf, finalOutput, StandardCopyOption.REPLACE_EXISTING);

        String displayPdfName = targetSheets.size() == 1 && "INDIVIDUAL".equalsIgnoreCase(request.getOutputMode())
                ? baseDisplayName + "_" + FileSecurityUtils.sanitizePdfBaseName(targetSheets.get(0)) + ".pdf"
                : baseDisplayName + ".pdf";

        conversion.setOutputFilename(displayPdfName);
        conversion.setStoredOutputFilename(storedOutput);
        conversion.setOutputFileSize(Files.size(finalOutput));
        conversion.setPageCount(pageCount);

        if ("INDIVIDUAL".equalsIgnoreCase(request.getOutputMode())) {
            List<GeneratedFileDto> list = List.of(new GeneratedFileDto(
                    targetSheets.get(0),
                    displayPdfName,
                    storedOutput,
                    Files.size(finalOutput),
                    pageCount,
                    "/api/conversions/" + conversion.getId() + "/preview?sheetIndex=0",
                    "/api/conversions/" + conversion.getId() + "/download?sheetIndex=0"
            ));
            conversion.setIndividualOutputsJson(historyService.serializeGeneratedFiles(list));
        }
    }

    private void executeIndividualConversion(
            Conversion conversion,
            UploadedFile uploadedFile,
            Path sourcePath,
            List<String> targetSheets,
            ConversionRequest request,
            String baseDisplayName,
            Path workDir
    ) throws IOException {
        List<GeneratedFileDto> sheetOutputs = new ArrayList<>();
        List<Path> storedSheetPaths = new ArrayList<>();
        int totalPages = 0;

        for (int i = 0; i < targetSheets.size(); i++) {
            String sheetName = targetSheets.get(i);
            Path sheetWorkDir = workDir.resolve("sheet-" + i);
            Path renderedPdf = renderSheetsToVerifiedPdf(
                    sourcePath,
                    uploadedFile.getFileType(),
                    List.of(sheetName),
                    request,
                    sheetWorkDir
            );

            int sheetPages = pdfService.inspectAndVerifyPdf(renderedPdf);
            totalPages += sheetPages;

            String storedPdfName = UUID.randomUUID() + ".pdf";
            Path storedPdfPath = storageService.resolveOutputFile(storedPdfName);
            Files.copy(renderedPdf, storedPdfPath, StandardCopyOption.REPLACE_EXISTING);
            long size = Files.size(storedPdfPath);

            String safeSheetDisplay = FileSecurityUtils.sanitizePdfBaseName(sheetName);
            String displayFilename = baseDisplayName + "_" + safeSheetDisplay + ".pdf";

            storedSheetPaths.add(storedPdfPath);
            sheetOutputs.add(new GeneratedFileDto(
                    sheetName,
                    displayFilename,
                    storedPdfName,
                    size,
                    sheetPages,
                    "/api/conversions/" + conversion.getId() + "/preview?sheetIndex=" + i,
                    "/api/conversions/" + conversion.getId() + "/download?sheetIndex=" + i
            ));
        }

        String storedZipName = UUID.randomUUID() + ".zip";
        Path zipPath = storageService.resolveOutputFile(storedZipName);
        packagePdfsIntoZip(zipPath, sheetOutputs, storedSheetPaths);

        conversion.setOutputFilename(baseDisplayName + "_sheets.zip");
        conversion.setStoredOutputFilename(storedZipName);
        conversion.setOutputFileSize(Files.size(zipPath));
        conversion.setPageCount(totalPages);
        conversion.setIndividualOutputsJson(historyService.serializeGeneratedFiles(sheetOutputs));
    }

    private Path renderSheetsToVerifiedPdf(
            Path sourcePath,
            String fileType,
            List<String> sheets,
            ConversionRequest request,
            Path subWorkDir
    ) throws IOException {
        Files.createDirectories(subWorkDir);
        Path outDir = subWorkDir.resolve("out");
        Path profileDir = subWorkDir.resolve("lo-profile");

        Path preparedWorkbook = workbookPreprocessor.prepareWorkbookForConversion(
                sourcePath,
                fileType,
                sheets,
                request,
                subWorkDir
        );

        Path generatedPdf = libreOfficeRunner.convertWorkbookToPdf(preparedWorkbook, outDir, profileDir);
        pdfService.inspectAndVerifyPdf(generatedPdf);

        if (request.getPageRange() != null && !request.getPageRange().isBlank()) {
            Path rangedPdf = subWorkDir.resolve("ranged.pdf");
            pdfService.extractPageRange(generatedPdf, rangedPdf, request.getPageRange());
            pdfService.inspectAndVerifyPdf(rangedPdf);
            return rangedPdf;
        }
        return generatedPdf;
    }

    private void packagePdfsIntoZip(Path zipPath, List<GeneratedFileDto> metas, List<Path> pdfPaths) throws IOException {
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zipPath))) {
            for (int i = 0; i < metas.size(); i++) {
                String entryName = metas.get(i).filename();
                zos.putNextEntry(new ZipEntry(entryName));
                try (InputStream in = Files.newInputStream(pdfPaths.get(i))) {
                    in.transferTo(zos);
                }
                zos.closeEntry();
            }
        }
    }

    private List<String> resolveTargetSheets(Long fileId, ConversionRequest request) {
        if (request.getSelectedSheets() != null && !request.getSelectedSheets().isEmpty()) {
            return request.getSelectedSheets().stream()
                    .filter(s -> s != null && !s.isBlank())
                    .distinct()
                    .toList();
        }
        WorkbookInfoResponse wb = processingService.inspectWorkbook(fileId);
        List<String> allSheets = wb.sheets().stream().map(s -> s.name()).toList();
        if (allSheets.isEmpty()) {
            throw new BadRequestException("Workbook does not contain any worksheets to convert.");
        }
        return allSheets;
    }

    private String normalizeUpper(String val, String fallback) {
        return (val == null || val.isBlank()) ? fallback : val.trim().toUpperCase(Locale.ROOT);
    }
}
