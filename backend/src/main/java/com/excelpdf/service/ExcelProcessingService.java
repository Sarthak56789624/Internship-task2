package com.excelpdf.service;

import com.excelpdf.converter.CsvToExcelConverter;
import com.excelpdf.dto.SheetInfoDto;
import com.excelpdf.dto.WorkbookInfoResponse;
import com.excelpdf.entity.UploadedFile;
import com.excelpdf.exception.InvalidFileException;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFDrawing;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class ExcelProcessingService {

    private final ExcelUploadService uploadService;
    private final StorageService storageService;
    private final CsvToExcelConverter csvToExcelConverter;

    public ExcelProcessingService(
            ExcelUploadService uploadService,
            StorageService storageService,
            CsvToExcelConverter csvToExcelConverter
    ) {
        this.uploadService = uploadService;
        this.storageService = storageService;
        this.csvToExcelConverter = csvToExcelConverter;
    }

    @Transactional(readOnly = true)
    public WorkbookInfoResponse inspectWorkbook(Long fileId) {
        UploadedFile file = uploadService.getUploadedFileOrThrow(fileId);
        Path filePath = storageService.resolveUploadFile(file.getStoredFilename());
        if (!Files.exists(filePath)) {
            throw new InvalidFileException("Stored file is no longer available on disk for id: " + fileId);
        }

        String ext = file.getFileType().toLowerCase(Locale.ROOT);
        try (Workbook workbook = "csv".equals(ext)
                ? csvToExcelConverter.convertCsvToWorkbook(filePath, "Sheet1")
                : openWorkbook(filePath)) {

            int sheetCount = workbook.getNumberOfSheets();
            List<SheetInfoDto> sheets = new ArrayList<>(sheetCount);
            int nonEmptyCount = 0;

            for (int i = 0; i < sheetCount; i++) {
                Sheet sheet = workbook.getSheetAt(i);
                SheetStats stats = analyzeSheet(sheet);
                boolean hidden = workbook.isSheetHidden(i) || workbook.isSheetVeryHidden(i);
                if (!stats.empty) {
                    nonEmptyCount++;
                }
                sheets.add(new SheetInfoDto(
                        i,
                        sheet.getSheetName(),
                        stats.rowCount,
                        stats.colCount,
                        stats.empty,
                        hidden,
                        sheet.getNumMergedRegions() > 0,
                        hasCharts(sheet)
                ));
            }

            return new WorkbookInfoResponse(
                    file.getId(),
                    file.getOriginalFilename(),
                    file.getFileSize(),
                    file.getFileType(),
                    sheetCount,
                    nonEmptyCount,
                    nonEmptyCount == 0,
                    sheets
            );
        } catch (InvalidFileException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InvalidFileException("Failed to inspect workbook metadata: " + ex.getMessage(), ex);
        }
    }

    private Workbook openWorkbook(Path path) throws Exception {
        try (InputStream in = Files.newInputStream(path)) {
            return WorkbookFactory.create(in);
        }
    }

    private SheetStats analyzeSheet(Sheet sheet) {
        int physicalRows = sheet.getPhysicalNumberOfRows();
        if (physicalRows == 0) {
            return new SheetStats(0, 0, true);
        }

        int maxCol = 0;
        int nonBlankCells = 0;
        int lastRow = sheet.getLastRowNum();

        for (int r = sheet.getFirstRowNum(); r <= lastRow; r++) {
            Row row = sheet.getRow(r);
            if (row == null) continue;
            short lastCell = row.getLastCellNum();
            if (lastCell > maxCol) {
                maxCol = lastCell;
            }
            for (int c = Math.max(0, row.getFirstCellNum()); c < lastCell; c++) {
                Cell cell = row.getCell(c);
                if (cell != null && !isCellBlank(cell)) {
                    nonBlankCells++;
                }
            }
        }

        int rowCount = Math.max(physicalRows, lastRow + 1);
        boolean isEmpty = nonBlankCells == 0 && sheet.getNumMergedRegions() == 0 && !hasCharts(sheet);
        return new SheetStats(isEmpty ? 0 : rowCount, isEmpty ? 0 : maxCol, isEmpty);
    }

    private boolean isCellBlank(Cell cell) {
        CellType type = cell.getCellType();
        if (type == CellType.BLANK) {
            return true;
        }
        if (type == CellType.STRING) {
            return cell.getStringCellValue() == null || cell.getStringCellValue().isBlank();
        }
        return false;
    }

    private boolean hasCharts(Sheet sheet) {
        try {
            if (sheet instanceof XSSFSheet xssfSheet) {
                XSSFDrawing drawing = xssfSheet.getDrawingPatriarch();
                return drawing != null && (!drawing.getCharts().isEmpty() || !drawing.getShapes().isEmpty());
            }
            if (sheet instanceof HSSFSheet hssfSheet) {
                return hssfSheet.getDrawingPatriarch() != null
                        && !hssfSheet.getDrawingPatriarch().getChildren().isEmpty();
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private record SheetStats(int rowCount, int colCount, boolean empty) {
    }
}
