package com.excelpdf.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "conversions")
public class Conversion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "uploaded_file_id", nullable = false)
    private UploadedFile uploadedFile;

    @Column(name = "output_filename", length = 255)
    private String outputFilename;

    @Column(name = "stored_output_filename", length = 255)
    private String storedOutputFilename;

    @Column(name = "page_size", nullable = false, length = 30)
    private String pageSize;

    @Column(name = "orientation", nullable = false, length = 30)
    private String orientation;

    @Column(name = "margin_preset", length = 30)
    private String marginPreset;

    @Column(name = "selected_sheets", columnDefinition = "TEXT")
    private String selectedSheets;

    @Column(name = "scaling_option", nullable = false, length = 50)
    private String scalingOption;

    @Column(name = "output_mode", nullable = false, length = 30)
    private String outputMode;

    @Column(name = "conversion_status", nullable = false, length = 30)
    private String conversionStatus;

    @Column(name = "conversion_date", nullable = false)
    private LocalDateTime conversionDate;

    @Column(name = "conversion_duration_ms")
    private Long conversionDurationMs;

    @Column(name = "output_file_size")
    private Long outputFileSize;

    @Column(name = "page_count")
    private Integer pageCount;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "individual_outputs_json", columnDefinition = "TEXT")
    private String individualOutputsJson;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public UploadedFile getUploadedFile() {
        return uploadedFile;
    }

    public void setUploadedFile(UploadedFile uploadedFile) {
        this.uploadedFile = uploadedFile;
    }

    public String getOutputFilename() {
        return outputFilename;
    }

    public void setOutputFilename(String outputFilename) {
        this.outputFilename = outputFilename;
    }

    public String getStoredOutputFilename() {
        return storedOutputFilename;
    }

    public void setStoredOutputFilename(String storedOutputFilename) {
        this.storedOutputFilename = storedOutputFilename;
    }

    public String getPageSize() {
        return pageSize;
    }

    public void setPageSize(String pageSize) {
        this.pageSize = pageSize;
    }

    public String getOrientation() {
        return orientation;
    }

    public void setOrientation(String orientation) {
        this.orientation = orientation;
    }

    public String getMarginPreset() {
        return marginPreset;
    }

    public void setMarginPreset(String marginPreset) {
        this.marginPreset = marginPreset;
    }

    public String getSelectedSheets() {
        return selectedSheets;
    }

    public void setSelectedSheets(String selectedSheets) {
        this.selectedSheets = selectedSheets;
    }

    public String getScalingOption() {
        return scalingOption;
    }

    public void setScalingOption(String scalingOption) {
        this.scalingOption = scalingOption;
    }

    public String getOutputMode() {
        return outputMode;
    }

    public void setOutputMode(String outputMode) {
        this.outputMode = outputMode;
    }

    public String getConversionStatus() {
        return conversionStatus;
    }

    public void setConversionStatus(String conversionStatus) {
        this.conversionStatus = conversionStatus;
    }

    public LocalDateTime getConversionDate() {
        return conversionDate;
    }

    public void setConversionDate(LocalDateTime conversionDate) {
        this.conversionDate = conversionDate;
    }

    public Long getConversionDurationMs() {
        return conversionDurationMs;
    }

    public void setConversionDurationMs(Long conversionDurationMs) {
        this.conversionDurationMs = conversionDurationMs;
    }

    public Long getOutputFileSize() {
        return outputFileSize;
    }

    public void setOutputFileSize(Long outputFileSize) {
        this.outputFileSize = outputFileSize;
    }

    public Integer getPageCount() {
        return pageCount;
    }

    public void setPageCount(Integer pageCount) {
        this.pageCount = pageCount;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getIndividualOutputsJson() {
        return individualOutputsJson;
    }

    public void setIndividualOutputsJson(String individualOutputsJson) {
        this.individualOutputsJson = individualOutputsJson;
    }
}
