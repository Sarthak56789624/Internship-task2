package com.excelpdf.controller;

import com.excelpdf.dto.ConversionRequest;
import com.excelpdf.dto.ConversionResponse;
import com.excelpdf.dto.GeneratedFileDto;
import com.excelpdf.entity.Conversion;
import com.excelpdf.exception.BadRequestException;
import com.excelpdf.exception.ConversionException;
import com.excelpdf.service.ConversionHistoryService;
import com.excelpdf.service.ExcelToPdfService;
import com.excelpdf.service.PdfService;
import com.excelpdf.service.StorageService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/conversions")
public class ConversionController {

    private final ExcelToPdfService excelToPdfService;
    private final ConversionHistoryService historyService;
    private final StorageService storageService;
    private final PdfService pdfService;

    public ConversionController(
            ExcelToPdfService excelToPdfService,
            ConversionHistoryService historyService,
            StorageService storageService,
            PdfService pdfService
    ) {
        this.excelToPdfService = excelToPdfService;
        this.historyService = historyService;
        this.storageService = storageService;
        this.pdfService = pdfService;
    }

    @PostMapping("/{fileId}/convert")
    public ResponseEntity<ConversionResponse> convertToPdf(
            @PathVariable Long fileId,
            @Valid @RequestBody(required = false) ConversionRequest request
    ) {
        ConversionRequest effectiveRequest = request != null ? request : new ConversionRequest();
        ConversionResponse response = excelToPdfService.convertToPdf(fileId, effectiveRequest);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{conversionId}")
    public ResponseEntity<ConversionResponse> getConversion(@PathVariable Long conversionId) {
        return ResponseEntity.ok(historyService.getConversion(conversionId));
    }

    @GetMapping("/{conversionId}/preview")
    public ResponseEntity<Resource> previewPdf(
            @PathVariable Long conversionId,
            @RequestParam(value = "sheetIndex", required = false) Integer sheetIndex
    ) {
        ResolvedOutput resolved = resolveOutputTarget(conversionId, sheetIndex, true);
        Resource resource = pdfService.loadAsResource(resolved.filePath());

        ContentDisposition disposition = ContentDisposition.inline()
                .filename(resolved.displayFilename(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(resource);
    }

    @GetMapping("/{conversionId}/download")
    public ResponseEntity<Resource> downloadOutput(
            @PathVariable Long conversionId,
            @RequestParam(value = "sheetIndex", required = false) Integer sheetIndex
    ) {
        ResolvedOutput resolved = resolveOutputTarget(conversionId, sheetIndex, false);
        Resource resource = pdfService.loadAsResource(resolved.filePath());

        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(resolved.displayFilename(), StandardCharsets.UTF_8)
                .build();

        MediaType mediaType = resolved.displayFilename().toLowerCase().endsWith(".zip")
                ? MediaType.parseMediaType("application/zip")
                : MediaType.APPLICATION_PDF;

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(resource);
    }

    @GetMapping("/history")
    public ResponseEntity<List<ConversionResponse>> getHistory() {
        return ResponseEntity.ok(historyService.getAllHistory());
    }

    @DeleteMapping("/history/{conversionId}")
    public ResponseEntity<Map<String, Object>> deleteHistory(@PathVariable Long conversionId) {
        historyService.deleteHistory(conversionId);
        return ResponseEntity.ok(Map.of(
                "deleted", true,
                "conversionId", conversionId
        ));
    }

    private ResolvedOutput resolveOutputTarget(Long conversionId, Integer sheetIndex, boolean previewMode) {
        Conversion conversion = historyService.getConversionEntityOrThrow(conversionId);
        if (!"COMPLETED".equals(conversion.getConversionStatus())) {
            throw new ConversionException("Conversion id=" + conversionId + " is not completed (status=" + conversion.getConversionStatus() + ").");
        }

        List<GeneratedFileDto> individualFiles = historyService.deserializeGeneratedFiles(
                conversion.getIndividualOutputsJson(), conversionId);

        if (!individualFiles.isEmpty()) {
            if (sheetIndex != null) {
                if (sheetIndex < 0 || sheetIndex >= individualFiles.size()) {
                    throw new BadRequestException("Invalid sheetIndex " + sheetIndex + " for conversion " + conversionId);
                }
                GeneratedFileDto selected = individualFiles.get(sheetIndex);
                return new ResolvedOutput(
                        storageService.resolveOutputFile(selected.storedFilename()),
                        selected.filename()
                );
            }
            if (previewMode) {
                GeneratedFileDto first = individualFiles.get(0);
                return new ResolvedOutput(
                        storageService.resolveOutputFile(first.storedFilename()),
                        first.filename()
                );
            }
        } else if (sheetIndex != null) {
            throw new BadRequestException("Individual sheet outputs are not available for combined conversion id=" + conversionId);
        }

        if (conversion.getStoredOutputFilename() == null || conversion.getStoredOutputFilename().isBlank()) {
            throw new ConversionException("No output file stored for conversion id=" + conversionId);
        }
        return new ResolvedOutput(
                storageService.resolveOutputFile(conversion.getStoredOutputFilename()),
                conversion.getOutputFilename() != null ? conversion.getOutputFilename() : "converted.pdf"
        );
    }

    private record ResolvedOutput(Path filePath, String displayFilename) {
    }
}
