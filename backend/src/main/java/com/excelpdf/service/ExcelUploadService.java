package com.excelpdf.service;

import com.excelpdf.config.AppProperties;
import com.excelpdf.dto.FileUploadResponse;
import com.excelpdf.entity.UploadedFile;
import com.excelpdf.exception.InvalidFileException;
import com.excelpdf.exception.ResourceNotFoundException;
import com.excelpdf.repository.UploadedFileRepository;
import com.excelpdf.util.FileSecurityUtils;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;

@Service
public class ExcelUploadService {

    private static final Logger log = LoggerFactory.getLogger(ExcelUploadService.class);

    private final UploadedFileRepository uploadedFileRepository;
    private final StorageService storageService;
    private final AppProperties appProperties;

    public ExcelUploadService(
            UploadedFileRepository uploadedFileRepository,
            StorageService storageService,
            AppProperties appProperties
    ) {
        this.uploadedFileRepository = uploadedFileRepository;
        this.storageService = storageService;
        this.appProperties = appProperties;
    }

    @Transactional
    public FileUploadResponse uploadFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("Uploaded file is empty. Please select a valid Excel or CSV file.");
        }

        long maxBytes = appProperties.getStorage().getMaxFileSizeBytes();
        if (file.getSize() > maxBytes) {
            throw new InvalidFileException("File size exceeds maximum limit of " + (maxBytes / (1024 * 1024)) + " MB.");
        }

        String displayFilename = FileSecurityUtils.sanitizeDisplayFilename(file.getOriginalFilename());
        String extension = FileSecurityUtils.extractAndValidateExtension(displayFilename);
        String storedFilename = FileSecurityUtils.generateStoredFilename(extension);
        Path targetPath = storageService.resolveUploadFile(storedFilename);

        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            verifyReadableSpreadsheet(targetPath, extension);
        } catch (InvalidFileException ex) {
            deleteQuietly(targetPath);
            throw ex;
        } catch (IOException ex) {
            deleteQuietly(targetPath);
            throw new InvalidFileException("Failed to store uploaded file: " + ex.getMessage(), ex);
        }

        UploadedFile entity = new UploadedFile();
        entity.setOriginalFilename(displayFilename);
        entity.setStoredFilename(storedFilename);
        entity.setFileSize(file.getSize());
        entity.setFileType(extension);
        entity.setUploadDate(LocalDateTime.now());

        UploadedFile saved = uploadedFileRepository.save(entity);
        log.info("Stored uploaded file id={} original='{}' stored='{}' size={}",
                saved.getId(), saved.getOriginalFilename(), saved.getStoredFilename(), saved.getFileSize());

        return new FileUploadResponse(
                saved.getId(),
                saved.getOriginalFilename(),
                saved.getFileSize(),
                saved.getFileType(),
                saved.getUploadDate()
        );
    }

    @Transactional(readOnly = true)
    public UploadedFile getUploadedFileOrThrow(Long fileId) {
        return uploadedFileRepository.findById(fileId)
                .orElseThrow(() -> new ResourceNotFoundException("Uploaded file not found with id: " + fileId));
    }

    private void verifyReadableSpreadsheet(Path path, String extension) {
        if ("csv".equalsIgnoreCase(extension)) {
            try {
                if (Files.size(path) == 0) {
                    throw new InvalidFileException("Uploaded CSV file is empty.");
                }
            } catch (IOException ex) {
                throw new InvalidFileException("Unable to read uploaded CSV file.", ex);
            }
            return;
        }

        try (InputStream in = Files.newInputStream(path);
             Workbook workbook = WorkbookFactory.create(in)) {
            if (workbook.getNumberOfSheets() == 0) {
                throw new InvalidFileException("Uploaded Excel workbook contains no worksheets.");
            }
        } catch (InvalidFileException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InvalidFileException("Uploaded file is corrupted or not a valid ." + extension + " spreadsheet.", ex);
        }
    }

    private void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
        }
    }
}
