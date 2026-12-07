package com.excelpdf.converter;

import com.excelpdf.exception.InvalidFileException;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class CsvToExcelConverter {

    private static final int MAX_COLUMN_WIDTH = 55 * 256;

    public XSSFWorkbook convertCsvToWorkbook(Path csvPath, String sheetName) {
        XSSFWorkbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet(sheetName != null && !sheetName.isBlank() ? sheetName : "Sheet1");

        CellStyle headerStyle = createHeaderStyle(workbook);
        CellStyle bodyStyle = createBodyStyle(workbook);

        int maxColumns = 0;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(Files.newInputStream(csvPath), StandardCharsets.UTF_8))) {
            reader.mark(1);
            int firstChar = reader.read();
            if (firstChar != 0xFEFF) {
                reader.reset();
            }

            CSVParser parser = CSVFormat.DEFAULT.builder()
                    .setIgnoreEmptyLines(false)
                    .setTrim(false)
                    .build()
                    .parse(reader);

            int rowIdx = 0;
            for (CSVRecord record : parser) {
                Row row = sheet.createRow(rowIdx);
                int colCount = record.size();
                maxColumns = Math.max(maxColumns, colCount);

                for (int c = 0; c < colCount; c++) {
                    String rawVal = record.get(c);
                    Cell cell = row.createCell(c);
                    cell.setCellStyle(rowIdx == 0 ? headerStyle : bodyStyle);
                    setTypedValue(cell, rawVal, rowIdx == 0);
                }
                rowIdx++;
            }
        } catch (IOException ex) {
            try {
                workbook.close();
            } catch (IOException ignored) {
            }
            throw new InvalidFileException("Failed to read CSV file: " + ex.getMessage(), ex);
        }

        for (int c = 0; c < maxColumns; c++) {
            try {
                sheet.autoSizeColumn(c);
                int currentWidth = sheet.getColumnWidth(c) + 512;
                sheet.setColumnWidth(c, Math.min(currentWidth, MAX_COLUMN_WIDTH));
            } catch (Exception ignored) {
                sheet.setColumnWidth(c, 18 * 256);
            }
        }

        return workbook;
    }

    private void setTypedValue(Cell cell, String value, boolean isHeader) {
        if (value == null) {
            cell.setCellValue("");
            return;
        }
        if (!isHeader && value.matches("^-?\\d+(\\.\\d+)?$") && value.length() < 15) {
            try {
                cell.setCellValue(Double.parseDouble(value));
                return;
            } catch (NumberFormatException ignored) {
            }
        }
        cell.setCellValue(value);
    }

    private CellStyle createHeaderStyle(XSSFWorkbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 10);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        applyThinBorders(style);
        return style;
    }

    private CellStyle createBodyStyle(XSSFWorkbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setFontHeightInPoints((short) 10);
        style.setFont(font);
        applyThinBorders(style);
        return style;
    }

    private void applyThinBorders(CellStyle style) {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
    }
}
