package com.excelpdf.converter;

import com.excelpdf.dto.ConversionRequest;
import com.excelpdf.exception.BadRequestException;
import com.excelpdf.exception.InvalidFileException;
import org.apache.poi.ss.usermodel.PrintSetup;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.SheetVisibility;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbookType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Component
public class WorkbookPreprocessor {

    private static final Logger log = LoggerFactory.getLogger(WorkbookPreprocessor.class);

    private final CsvToExcelConverter csvToExcelConverter;

    public WorkbookPreprocessor(CsvToExcelConverter csvToExcelConverter) {
        this.csvToExcelConverter = csvToExcelConverter;
    }

    /**
     * Prepares a sanitized temporary workbook containing only the requested worksheets
     * and configured print/page setup options for LibreOffice PDF rendering.
     */
    public Path prepareWorkbookForConversion(
            Path sourceFile,
            String fileType,
            List<String> targetSheetNames,
            ConversionRequest request,
            Path workingDir
    ) {
        String ext = fileType.toLowerCase(Locale.ROOT);
        boolean isCsv = "csv".equals(ext);

        try (Workbook workbook = isCsv
                ? csvToExcelConverter.convertCsvToWorkbook(sourceFile, "Sheet1")
                : openSpreadsheet(sourceFile)) {

            if (workbook.getNumberOfSheets() == 0) {
                throw new InvalidFileException("Workbook contains no worksheets.");
            }

            // Ensure macro-enabled (.xlsm) files are written out as macro-free .xlsx
            String outputExt = "xls".equals(ext) ? "xls" : "xlsx";
            if (workbook instanceof XSSFWorkbook xssfWorkbook && "xlsm".equals(ext)) {
                xssfWorkbook.setWorkbookType(XSSFWorkbookType.XLSX);
            }

            Set<String> selectedSet = new HashSet<>(targetSheetNames);
            validateSelectedSheetsExist(workbook, selectedSet);

            // Unhide selected sheets and hide unselected sheets to preserve cross-sheet formulas
            int firstVisibleSelectedIndex = -1;
            for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
                Sheet sheet = workbook.getSheetAt(i);
                if (selectedSet.contains(sheet.getSheetName())) {
                    workbook.setSheetVisibility(i, SheetVisibility.VISIBLE);
                    if (firstVisibleSelectedIndex < 0) {
                        firstVisibleSelectedIndex = i;
                    }
                    applySheetPrintSettings(sheet, request);
                } else {
                    workbook.setSheetVisibility(i, SheetVisibility.VERY_HIDDEN);
                }
            }

            if (firstVisibleSelectedIndex >= 0) {
                workbook.setActiveSheet(firstVisibleSelectedIndex);
                workbook.setFirstVisibleTab(firstVisibleSelectedIndex);
            }

            // Evaluate formulas before hiding/exporting if possible without failing on unsupported functions
            try {
                workbook.setForceFormulaRecalculation(true);
            } catch (Exception ex) {
                log.debug("Could not mark formula recalculation flag: {}", ex.getMessage());
            }

            Path preparedPath = workingDir.resolve("prepared_workbook." + outputExt);
            try (OutputStream out = Files.newOutputStream(preparedPath)) {
                workbook.write(out);
            }
            return preparedPath;
        } catch (BadRequestException | InvalidFileException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InvalidFileException("Unable to prepare workbook for conversion: " + ex.getMessage(), ex);
        }
    }

    private Workbook openSpreadsheet(Path sourceFile) throws IOException {
        try (InputStream in = Files.newInputStream(sourceFile)) {
            return WorkbookFactory.create(in);
        }
    }

    private void validateSelectedSheetsExist(Workbook workbook, Set<String> selectedSet) {
        if (selectedSet.isEmpty()) {
            throw new BadRequestException("At least one worksheet must be selected for conversion.");
        }
        Set<String> available = new HashSet<>();
        for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
            available.add(workbook.getSheetName(i));
        }
        for (String requested : selectedSet) {
            if (!available.contains(requested)) {
                throw new BadRequestException("Selected worksheet '" + requested + "' does not exist in this workbook.");
            }
        }
    }

    private void applySheetPrintSettings(Sheet sheet, ConversionRequest request) {
        PrintSetup printSetup = sheet.getPrintSetup();

        // 1. Orientation
        boolean landscape = "LANDSCAPE".equalsIgnoreCase(request.getOrientation());
        printSetup.setLandscape(landscape);

        // 2. Page Size
        printSetup.setPaperSize(resolvePaperSize(request.getPageSize()));

        // 3. Margins (in inches)
        applyMargins(sheet, request);

        // 4. Scaling
        applyScaling(sheet, printSetup, request);

        // 5. Gridlines & Headings
        sheet.setPrintGridlines(request.isShowGridlines());
        sheet.setDisplayGridlines(request.isShowGridlines());
        sheet.setPrintRowAndColumnHeadings(request.isShowRowColHeadings());

        // 6. Repeat Header Rows
        if (request.isRepeatHeaderRows()) {
            String range = (request.getHeaderRowsRange() == null || request.getHeaderRowsRange().isBlank())
                    ? "1:1"
                    : request.getHeaderRowsRange().trim();
            try {
                sheet.setRepeatingRows(CellRangeAddress.valueOf(range));
            } catch (IllegalArgumentException ex) {
                throw new BadRequestException("Invalid repeating header rows range '" + range + "'. Expected format like '1:1' or '1:2'.");
            }
        }
    }

    private short resolvePaperSize(String pageSize) {
        if (pageSize == null) return PrintSetup.A4_PAPERSIZE;
        return switch (pageSize.trim().toUpperCase(Locale.ROOT)) {
            case "A3" -> PrintSetup.A3_PAPERSIZE;
            case "A5" -> PrintSetup.A5_PAPERSIZE;
            case "LETTER" -> PrintSetup.LETTER_PAPERSIZE;
            case "LEGAL" -> PrintSetup.LEGAL_PAPERSIZE;
            default -> PrintSetup.A4_PAPERSIZE;
        };
    }

    private void applyMargins(Sheet sheet, ConversionRequest request) {
        String preset = request.getMarginPreset() == null
                ? "NORMAL"
                : request.getMarginPreset().trim().toUpperCase(Locale.ROOT);

        double top = 0.75;
        double bottom = 0.75;
        double left = 0.7;
        double right = 0.7;

        switch (preset) {
            case "NARROW" -> {
                top = 0.25;
                bottom = 0.25;
                left = 0.25;
                right = 0.25;
            }
            case "WIDE" -> {
                top = 1.0;
                bottom = 1.0;
                left = 1.0;
                right = 1.0;
            }
            case "CUSTOM" -> {
                top = sanitizeMargin(request.getCustomTopMargin(), 0.75);
                bottom = sanitizeMargin(request.getCustomBottomMargin(), 0.75);
                left = sanitizeMargin(request.getCustomLeftMargin(), 0.7);
                right = sanitizeMargin(request.getCustomRightMargin(), 0.7);
            }
            default -> {
                // NORMAL defaults already set
            }
        }

        sheet.setMargin(Sheet.TopMargin, top);
        sheet.setMargin(Sheet.BottomMargin, bottom);
        sheet.setMargin(Sheet.LeftMargin, left);
        sheet.setMargin(Sheet.RightMargin, right);
    }

    private double sanitizeMargin(Double value, double fallback) {
        if (value == null || value < 0 || value > 5) {
            return fallback;
        }
        return value;
    }

    private void applyScaling(Sheet sheet, PrintSetup printSetup, ConversionRequest request) {
        String scaling = request.getScalingOption() == null
                ? "FIT_ALL_COLUMNS"
                : request.getScalingOption().trim().toUpperCase(Locale.ROOT);

        switch (scaling) {
            case "FIT_ALL_COLUMNS" -> {
                sheet.setAutobreaks(true);
                sheet.setFitToPage(true);
                printSetup.setFitWidth((short) 1);
                printSetup.setFitHeight((short) 0);
            }
            case "FIT_ONE_PAGE" -> {
                sheet.setAutobreaks(true);
                sheet.setFitToPage(true);
                printSetup.setFitWidth((short) 1);
                printSetup.setFitHeight((short) 1);
            }
            case "CUSTOM" -> {
                int percent = request.getCustomScalePercent() != null ? request.getCustomScalePercent() : 100;
                int clamped = Math.max(10, Math.min(400, percent));
                sheet.setFitToPage(false);
                printSetup.setScale((short) clamped);
            }
            default -> {
                // ACTUAL_SIZE
                sheet.setFitToPage(false);
                printSetup.setScale((short) 100);
            }
        }
    }
}
