package com.excelpdf.support;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class TestSpreadsheetFactory {

    private TestSpreadsheetFactory() {
    }

    public static byte[] createMultiSheetXlsx() throws IOException {
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            populateStyledSheet(wb, "Summary", "SUMMARY_MARKER_ALPHA", 15);
            populateStyledSheet(wb, "Details", "DETAILS_MARKER_BETA", 25);
            populateStyledSheet(wb, "Appendix", "APPENDIX_MARKER_GAMMA", 10);
            wb.createSheet("EmptyTab");
            return toBytes(wb);
        }
    }

    public static byte[] createSingleSheetXls() throws IOException {
        try (HSSFWorkbook wb = new HSSFWorkbook()) {
            populateStyledSheet(wb, "LegacyReport", "LEGACY_HSSF_MARKER", 12);
            return toBytes(wb);
        }
    }

    public static byte[] createEmptyWorkbookXlsx() throws IOException {
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            wb.createSheet("BlankOne");
            wb.createSheet("BlankTwo");
            return toBytes(wb);
        }
    }

    public static byte[] createLargeXlsx(int rows) throws IOException {
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("LargeDataset");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("ID");
            header.createCell(1).setCellValue("Department");
            header.createCell(2).setCellValue("Quarter");
            header.createCell(3).setCellValue("Revenue");

            for (int r = 1; r <= rows; r++) {
                Row row = sheet.createRow(r);
                row.createCell(0).setCellValue(r);
                row.createCell(1).setCellValue("Dept-" + (r % 12));
                row.createCell(2).setCellValue("Q" + ((r % 4) + 1));
                row.createCell(3).setCellValue(1000.0 + r * 1.5);
            }
            return toBytes(wb);
        }
    }

    public static byte[] createSampleCsv() {
        String csv = """
                Employee,Role,Location,Salary
                Alice Johnson,Principal Engineer,Seattle,185000
                Bob Smith,Product Manager,Austin,162000
                Carol Lee,Data Scientist,Boston,174000
                """;
        return csv.getBytes(StandardCharsets.UTF_8);
    }

    private static void populateStyledSheet(Workbook wb, String sheetName, String marker, int rowCount) {
        Sheet sheet = wb.createSheet(sheetName);
        CellStyle headerStyle = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        headerStyle.setFont(font);
        headerStyle.setFillForegroundColor(IndexedColors.LIGHT_CORNFLOWER_BLUE.getIndex());
        headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        headerStyle.setBorderBottom(BorderStyle.THIN);

        Row titleRow = sheet.createRow(0);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue(marker);
        titleCell.setCellStyle(headerStyle);
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 2));

        Row header = sheet.createRow(1);
        String[] cols = {"Item", "Category", "Amount"};
        for (int c = 0; c < cols.length; c++) {
            Cell cell = header.createCell(c);
            cell.setCellValue(cols[c]);
            cell.setCellStyle(headerStyle);
        }

        for (int r = 2; r < rowCount + 2; r++) {
            Row row = sheet.createRow(r);
            row.createCell(0).setCellValue(sheetName + " Row " + r);
            row.createCell(1).setCellValue("Category " + (r % 3));
            row.createCell(2).setCellValue((r + 1) * 125.50);
        }

        for (int c = 0; c < 3; c++) {
            sheet.setColumnWidth(c, 22 * 256);
        }
    }

    private static byte[] toBytes(Workbook wb) throws IOException {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            wb.write(out);
            return out.toByteArray();
        }
    }
}
