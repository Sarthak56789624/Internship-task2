package com.excelpdf;

import com.excelpdf.config.AppProperties;
import com.excelpdf.converter.CsvToExcelConverter;
import com.excelpdf.converter.LibreOfficeDetector;
import com.excelpdf.converter.WorkbookPreprocessor;
import com.excelpdf.dto.ConversionRequest;
import com.excelpdf.exception.BadRequestException;
import com.excelpdf.exception.InvalidFileException;
import com.excelpdf.service.PdfService;
import com.excelpdf.support.TestSpreadsheetFactory;
import com.excelpdf.util.FileSecurityUtils;
import com.excelpdf.util.PageRangeParser;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.poi.ss.usermodel.SheetVisibility;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UnitAndValidationTests {

    @TempDir
    Path tempDir;

    @Test
    void fileSecurityRejectsTraversalAndUnsupportedExtensions() {
        assertThat(FileSecurityUtils.extractAndValidateExtension("report.xlsx")).isEqualTo("xlsx");
        assertThat(FileSecurityUtils.extractAndValidateExtension("legacy.XLS")).isEqualTo("xls");
        assertThat(FileSecurityUtils.extractAndValidateExtension("macro.xlsm")).isEqualTo("xlsm");
        assertThat(FileSecurityUtils.extractAndValidateExtension("data.csv")).isEqualTo("csv");

        assertThatThrownBy(() -> FileSecurityUtils.extractAndValidateExtension("payload.exe"))
                .isInstanceOf(InvalidFileException.class);
        assertThatThrownBy(() -> FileSecurityUtils.resolveSafeChildPath(tempDir, "../../etc/passwd"))
                .isInstanceOf(InvalidFileException.class);
    }

    @Test
    void pageRangeParserHandlesRangesAndRejectsInvalidBounds() {
        assertThat(PageRangeParser.parse("1-3, 5", 6)).containsExactly(1, 2, 3, 5);
        assertThat(PageRangeParser.parse("", 3)).containsExactly(1, 2, 3);

        assertThatThrownBy(() -> PageRangeParser.parse("4-2", 5))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> PageRangeParser.parse("1-8", 5))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> PageRangeParser.parse("abc", 5))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void csvConverterCreatesStyledWorkbook() throws Exception {
        Path csvPath = tempDir.resolve("people.csv");
        Files.write(csvPath, TestSpreadsheetFactory.createSampleCsv());

        CsvToExcelConverter converter = new CsvToExcelConverter();
        try (XSSFWorkbook wb = converter.convertCsvToWorkbook(csvPath, "People")) {
            assertThat(wb.getNumberOfSheets()).isEqualTo(1);
            assertThat(wb.getSheetAt(0).getSheetName()).isEqualTo("People");
            assertThat(wb.getSheetAt(0).getRow(1).getCell(0).getStringCellValue()).isEqualTo("Alice Johnson");
            assertThat(wb.getSheetAt(0).getRow(1).getCell(3).getNumericCellValue()).isEqualTo(185000.0);
        }
    }

    @Test
    void workbookPreprocessorHidesUnselectedSheetsAndAppliesPageSettings() throws Exception {
        Path source = tempDir.resolve("multi.xlsx");
        Files.write(source, TestSpreadsheetFactory.createMultiSheetXlsx());

        ConversionRequest req = new ConversionRequest();
        req.setOrientation("LANDSCAPE");
        req.setPageSize("LETTER");
        req.setMarginPreset("NARROW");
        req.setScalingOption("FIT_ONE_PAGE");
        req.setShowGridlines(true);
        req.setShowRowColHeadings(true);
        req.setRepeatHeaderRows(true);
        req.setHeaderRowsRange("1:2");

        WorkbookPreprocessor preprocessor = new WorkbookPreprocessor(new CsvToExcelConverter());
        Path prepared = preprocessor.prepareWorkbookForConversion(
                source, "xlsx", List.of("Details"), req, tempDir);

        try (Workbook wb = WorkbookFactory.create(Files.newInputStream(prepared))) {
            assertThat(wb.getSheetVisibility(wb.getSheetIndex("Details"))).isEqualTo(SheetVisibility.VISIBLE);
            assertThat(wb.getSheetVisibility(wb.getSheetIndex("Summary"))).isEqualTo(SheetVisibility.VERY_HIDDEN);
            assertThat(wb.getSheet("Details").getPrintSetup().getLandscape()).isTrue();
            assertThat(wb.getSheet("Details").isPrintGridlines()).isTrue();
            assertThat(wb.getSheet("Details").isPrintRowAndColumnHeadings()).isTrue();
            assertThat(wb.getSheet("Details").getRepeatingRows()).isNotNull();
        }
    }

    @Test
    void detectorHandlesInvalidConfiguredPathGracefully() {
        AppProperties props = new AppProperties();
        props.getLibreoffice().setExecutablePath(tempDir.resolve("nonexistent-soffice").toString());
        LibreOfficeDetector detector = new LibreOfficeDetector(props);
        assertThat(detector.detectExecutable()).isEmpty();
    }

    @Test
    void pdfServiceVerifiesAndExtractsRequestedPageRange() throws Exception {
        Path sourcePdf = tempDir.resolve("source.pdf");
        Path slicedPdf = tempDir.resolve("sliced.pdf");
        try (PDDocument doc = new PDDocument()) {
            for (int i = 0; i < 4; i++) {
                doc.addPage(new PDPage());
            }
            doc.save(sourcePdf.toFile());
        }

        PdfService pdfService = new PdfService();
        assertThat(pdfService.inspectAndVerifyPdf(sourcePdf)).isEqualTo(4);

        int extractedPages = pdfService.extractPageRange(sourcePdf, slicedPdf, "1, 3-4");
        assertThat(extractedPages).isEqualTo(3);
        assertThat(pdfService.inspectAndVerifyPdf(slicedPdf)).isEqualTo(3);
    }
}
