package com.excelpdf.controller;

import com.excelpdf.dto.FileUploadResponse;
import com.excelpdf.dto.WorkbookInfoResponse;
import com.excelpdf.service.ExcelProcessingService;
import com.excelpdf.service.ExcelUploadService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/files")
public class FileController {

    private final ExcelUploadService uploadService;
    private final ExcelProcessingService processingService;

    public FileController(ExcelUploadService uploadService, ExcelProcessingService processingService) {
        this.uploadService = uploadService;
        this.processingService = processingService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FileUploadResponse> uploadFile(@RequestParam("file") MultipartFile file) {
        FileUploadResponse response = uploadService.uploadFile(file);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{fileId}/workbook")
    public ResponseEntity<WorkbookInfoResponse> getWorkbookInfo(@PathVariable Long fileId) {
        WorkbookInfoResponse response = processingService.inspectWorkbook(fileId);
        return ResponseEntity.ok(response);
    }
}
