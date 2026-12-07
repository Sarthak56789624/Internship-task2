package com.excelpdf;

import com.excelpdf.converter.LibreOfficeDetector;
import com.excelpdf.dto.ConversionRequest;
import com.excelpdf.support.TestSpreadsheetFactory;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ExcelToPdfIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private LibreOfficeDetector libreOfficeDetector;

    @Test
    void invalidFileUploadReturnsBadRequest() throws Exception {
        MockMultipartFile badExt = new MockMultipartFile(
                "file", "notes.txt", "text/plain", "hello".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/files/upload").file(badExt))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid File"));

        MockMultipartFile corruptXlsx = new MockMultipartFile(
                "file", "broken.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "not-a-zip-excel".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/files/upload").file(corruptXlsx))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid File"));
    }

    @Test
    void emptyWorkbookInspectionDetectsEmptySheets() throws Exception {
        byte[] emptyBytes = TestSpreadsheetFactory.createEmptyWorkbookXlsx();
        long fileId = uploadFile("empty.xlsx", emptyBytes);

        mockMvc.perform(get("/api/files/{fileId}/workbook", fileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sheetCount").value(2))
                .andExpect(jsonPath("$.nonEmptySheetCount").value(0))
                .andExpect(jsonPath("$.emptyWorkbook").value(true))
                .andExpect(jsonPath("$.sheets[0].empty").value(true));
    }

    @Test
    void healthEndpointReportsSystemStatus() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.databaseConnected").value(true));
    }

    @Test
    void corsAllowsLocalhostDynamicVitePorts() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "cors-test.csv", "text/csv", TestSpreadsheetFactory.createSampleCsv());
        mockMvc.perform(multipart("/api/files/upload")
                        .file(file)
                        .header("Origin", "http://localhost:5175"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5175"));
    }

    @Test
    void singleSheetConversionExportsOnlyRequestedSheetAndSupportsPreviewDownloadHistory() throws Exception {
        Assumptions.assumeTrue(libreOfficeDetector.detectExecutable().isPresent(),
                "LibreOffice must be installed for live PDF rendering test");

        long fileId = uploadFile("multi.xlsx", TestSpreadsheetFactory.createMultiSheetXlsx());

        ConversionRequest req = new ConversionRequest();
        req.setSelectedSheets(List.of("Details"));
        req.setOrientation("LANDSCAPE");
        req.setPageSize("A4");
        req.setScalingOption("FIT_ALL_COLUMNS");
        req.setOutputMode("COMBINED");

        MvcResult convRes = mockMvc.perform(post("/api/conversions/{fileId}/convert", fileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversionStatus").value("COMPLETED"))
                .andExpect(jsonPath("$.pageCount").isNumber())
                .andReturn();

        JsonNode convJson = objectMapper.readTree(convRes.getResponse().getContentAsString());
        long conversionId = convJson.get("conversionId").asLong();

        // Preview endpoint returns valid inline PDF
        byte[] previewBytes = mockMvc.perform(get("/api/conversions/{id}/preview", conversionId))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andReturn().getResponse().getContentAsByteArray();

        try (PDDocument pdf = Loader.loadPDF(previewBytes)) {
            assertThat(pdf.getNumberOfPages()).isGreaterThanOrEqualTo(1);
            String extractedText = new PDFTextStripper().getText(pdf);
            assertThat(extractedText).contains("DETAILS_MARKER_BETA");
            assertThat(extractedText).doesNotContain("SUMMARY_MARKER_ALPHA");
            assertThat(extractedText).doesNotContain("APPENDIX_MARKER_GAMMA");
        }

        // Download endpoint returns identical valid PDF
        byte[] downloadBytes = mockMvc.perform(get("/api/conversions/{id}/download", conversionId))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(downloadBytes).isEqualTo(previewBytes);

        // History lists the conversion, and DELETE removes it cleanly
        mockMvc.perform(get("/api/conversions/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].conversionId").value(conversionId));

        mockMvc.perform(delete("/api/conversions/history/{id}", conversionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deleted").value(true));

        mockMvc.perform(get("/api/conversions/{id}", conversionId))
                .andExpect(status().isNotFound());
    }

    @Test
    void multipleSheetsIndividualPdfGenerationProducesZipAndIndividualPreviews() throws Exception {
        Assumptions.assumeTrue(libreOfficeDetector.detectExecutable().isPresent(),
                "LibreOffice must be installed for live PDF rendering test");

        long fileId = uploadFile("multi-individual.xlsx", TestSpreadsheetFactory.createMultiSheetXlsx());

        ConversionRequest req = new ConversionRequest();
        req.setSelectedSheets(List.of("Summary", "Appendix"));
        req.setOutputMode("INDIVIDUAL");

        MvcResult convRes = mockMvc.perform(post("/api/conversions/{fileId}/convert", fileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outputMode").value("INDIVIDUAL"))
                .andExpect(jsonPath("$.generatedFiles.length()").value(2))
                .andReturn();

        long conversionId = objectMapper.readTree(convRes.getResponse().getContentAsString())
                .get("conversionId").asLong();

        // Preview second individual sheet PDF
        byte[] sheet1Pdf = mockMvc.perform(get("/api/conversions/{id}/preview?sheetIndex=1", conversionId))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andReturn().getResponse().getContentAsByteArray();

        try (PDDocument pdf = Loader.loadPDF(sheet1Pdf)) {
            String text = new PDFTextStripper().getText(pdf);
            assertThat(text).contains("APPENDIX_MARKER_GAMMA");
            assertThat(text).doesNotContain("SUMMARY_MARKER_ALPHA");
        }

        // Main download returns ZIP containing 2 valid PDFs
        byte[] zipBytes = mockMvc.perform(get("/api/conversions/{id}/download", conversionId))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/zip"))
                .andReturn().getResponse().getContentAsByteArray();

        List<String> zipEntries = new ArrayList<>();
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(zipBytes))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                zipEntries.add(entry.getName());
            }
        }
        assertThat(zipEntries).hasSize(2);
    }

    @Test
    void xlsCsvAndLargeSpreadsheetConvertSuccessfully() throws Exception {
        Assumptions.assumeTrue(libreOfficeDetector.detectExecutable().isPresent(),
                "LibreOffice must be installed for live PDF rendering test");

        // XLS
        long xlsId = uploadFile("legacy.xls", TestSpreadsheetFactory.createSingleSheetXls());
        convertAndVerifyPdfContains(xlsId, "LEGACY_HSSF_MARKER");

        // CSV
        long csvId = uploadFile("employees.csv", TestSpreadsheetFactory.createSampleCsv());
        convertAndVerifyPdfContains(csvId, "Alice Johnson");

        // Large XLSX (2,000 rows) with pageRange slicing
        long largeId = uploadFile("large.xlsx", TestSpreadsheetFactory.createLargeXlsx(2000));
        MvcResult largeRes = mockMvc.perform(post("/api/conversions/{fileId}/convert", largeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConversionRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversionStatus").value("COMPLETED"))
                .andReturn();

        int pages = objectMapper.readTree(largeRes.getResponse().getContentAsString()).get("pageCount").asInt();
        assertThat(pages).isGreaterThan(5);

        ConversionRequest slicedReq = new ConversionRequest();
        slicedReq.setPageRange("1-2");
        slicedReq.setOrientation("LANDSCAPE");
        slicedReq.setPageSize("LETTER");
        slicedReq.setMarginPreset("WIDE");
        slicedReq.setShowRowColHeadings(true);

        mockMvc.perform(post("/api/conversions/{fileId}/convert", largeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(slicedReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversionStatus").value("COMPLETED"))
                .andExpect(jsonPath("$.pageCount").value(2));
    }

    @Test
    void concurrentConversionsCompleteWithoutProfileLocks() throws Exception {
        Assumptions.assumeTrue(libreOfficeDetector.detectExecutable().isPresent(),
                "LibreOffice must be installed for live PDF rendering test");

        long fileId = uploadFile("concurrent.xlsx", TestSpreadsheetFactory.createMultiSheetXlsx());
        int workers = 4;
        ExecutorService pool = Executors.newFixedThreadPool(workers);
        CountDownLatch startGate = new CountDownLatch(1);
        List<Callable<Integer>> tasks = new ArrayList<>();

        for (int i = 0; i < workers; i++) {
            tasks.add(() -> {
                startGate.await();
                ConversionRequest req = new ConversionRequest();
                req.setSelectedSheets(List.of("Summary"));
                MvcResult res = mockMvc.perform(post("/api/conversions/{fileId}/convert", fileId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                        .andExpect(status().isOk())
                        .andReturn();
                return objectMapper.readTree(res.getResponse().getContentAsString()).get("pageCount").asInt();
            });
        }

        List<Future<Integer>> futures = new ArrayList<>();
        for (Callable<Integer> t : tasks) {
            futures.add(pool.submit(t));
        }
        startGate.countDown();

        for (Future<Integer> f : futures) {
            assertThat(f.get()).isGreaterThanOrEqualTo(1);
        }
        pool.shutdown();
    }

    private long uploadFile(String filename, byte[] bytes) throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", filename, "application/octet-stream", bytes);
        MvcResult res = mockMvc.perform(multipart("/api/files/upload").file(file))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("fileId").asLong();
    }

    private void convertAndVerifyPdfContains(long fileId, String expectedText) throws Exception {
        MvcResult convRes = mockMvc.perform(post("/api/conversions/{fileId}/convert", fileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConversionRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversionStatus").value("COMPLETED"))
                .andReturn();

        long conversionId = objectMapper.readTree(convRes.getResponse().getContentAsString())
                .get("conversionId").asLong();

        byte[] pdfBytes = mockMvc.perform(get("/api/conversions/{id}/download", conversionId))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        try (PDDocument pdf = Loader.loadPDF(pdfBytes)) {
            String text = new PDFTextStripper().getText(pdf);
            assertThat(text).contains(expectedText);
        }
    }
}
