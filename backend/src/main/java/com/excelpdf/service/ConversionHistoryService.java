package com.excelpdf.service;

import com.excelpdf.dto.ConversionResponse;
import com.excelpdf.dto.GeneratedFileDto;
import com.excelpdf.entity.Conversion;
import com.excelpdf.entity.UploadedFile;
import com.excelpdf.exception.ResourceNotFoundException;
import com.excelpdf.repository.ConversionRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

@Service
public class ConversionHistoryService {

    private static final Logger log = LoggerFactory.getLogger(ConversionHistoryService.class);

    private final ConversionRepository conversionRepository;
    private final StorageService storageService;
    private final ObjectMapper objectMapper;

    public ConversionHistoryService(
            ConversionRepository conversionRepository,
            StorageService storageService,
            ObjectMapper objectMapper
    ) {
        this.conversionRepository = conversionRepository;
        this.storageService = storageService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Conversion saveConversion(Conversion conversion) {
        return conversionRepository.save(conversion);
    }

    @Transactional(readOnly = true)
    public List<ConversionResponse> getAllHistory() {
        return conversionRepository.findAllByOrderByConversionDateDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Conversion getConversionEntityOrThrow(Long conversionId) {
        return conversionRepository.findWithFileById(conversionId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversion record not found with id: " + conversionId));
    }

    @Transactional(readOnly = true)
    public ConversionResponse getConversion(Long conversionId) {
        return toResponse(getConversionEntityOrThrow(conversionId));
    }

    @Transactional
    public void deleteHistory(Long conversionId) {
        Conversion conversion = getConversionEntityOrThrow(conversionId);

        if (conversion.getStoredOutputFilename() != null && !conversion.getStoredOutputFilename().isBlank()) {
            deleteOutputQuietly(conversion.getStoredOutputFilename());
        }

        List<GeneratedFileDto> individualFiles = deserializeGeneratedFiles(conversion.getIndividualOutputsJson(), conversion.getId());
        for (GeneratedFileDto item : individualFiles) {
            if (item.storedFilename() != null && !item.storedFilename().isBlank()) {
                deleteOutputQuietly(item.storedFilename());
            }
        }

        conversionRepository.delete(conversion);
        log.info("Deleted conversion history record id={}", conversionId);
    }

    public String serializeGeneratedFiles(List<GeneratedFileDto> files) {
        if (files == null || files.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(files);
        } catch (Exception ex) {
            log.warn("Failed to serialize individual generated files metadata: {}", ex.getMessage());
            return null;
        }
    }

    public List<GeneratedFileDto> deserializeGeneratedFiles(String json, Long conversionId) {
        if (json == null || json.isBlank()) {
            return Collections.emptyList();
        }
        try {
            List<GeneratedFileDto> raw = objectMapper.readValue(json, new TypeReference<>() {});
            return raw;
        } catch (Exception ex) {
            log.warn("Failed to deserialize generated files for conversion {}: {}", conversionId, ex.getMessage());
            return Collections.emptyList();
        }
    }

    public ConversionResponse toResponse(Conversion c) {
        return toResponse(c, c.getUploadedFile());
    }

    public ConversionResponse toResponse(Conversion c, UploadedFile uploadedFile) {
        List<GeneratedFileDto> generatedFiles = deserializeGeneratedFiles(c.getIndividualOutputsJson(), c.getId());
        String previewUrl = "COMPLETED".equals(c.getConversionStatus())
                ? "/api/conversions/" + c.getId() + "/preview"
                : null;
        String downloadUrl = "COMPLETED".equals(c.getConversionStatus())
                ? "/api/conversions/" + c.getId() + "/download"
                : null;

        return new ConversionResponse(
                c.getId(),
                uploadedFile.getId(),
                uploadedFile.getOriginalFilename(),
                c.getOutputFilename(),
                c.getPageSize(),
                c.getOrientation(),
                c.getMarginPreset(),
                c.getSelectedSheets(),
                c.getScalingOption(),
                c.getOutputMode(),
                c.getConversionStatus(),
                c.getConversionDate(),
                c.getConversionDurationMs(),
                c.getOutputFileSize(),
                c.getPageCount(),
                c.getErrorMessage(),
                generatedFiles,
                previewUrl,
                downloadUrl
        );
    }

    private void deleteOutputQuietly(String storedFilename) {
        try {
            Path p = storageService.resolveOutputFile(storedFilename);
            Files.deleteIfExists(p);
        } catch (IOException ex) {
            log.warn("Failed to delete stored output file '{}': {}", storedFilename, ex.getMessage());
        }
    }
}
