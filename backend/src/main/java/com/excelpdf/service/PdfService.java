package com.excelpdf.service;

import com.excelpdf.exception.ConversionException;
import com.excelpdf.util.PageRangeParser;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Service
public class PdfService {

    /**
     * Verifies the generated PDF is readable with Apache PDFBox and returns its page count.
     */
    public int inspectAndVerifyPdf(Path pdfPath) {
        if (pdfPath == null || !Files.exists(pdfPath)) {
            throw new ConversionException("Generated PDF file does not exist.");
        }
        try (PDDocument document = Loader.loadPDF(pdfPath.toFile())) {
            int pages = document.getNumberOfPages();
            if (pages <= 0) {
                throw new ConversionException("Generated PDF contains zero pages.");
            }
            return pages;
        } catch (ConversionException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ConversionException("Generated PDF failed PDFBox verification: " + ex.getMessage(), ex);
        }
    }

    /**
     * Extracts specific 1-based pages or ranges (e.g. "1-3, 5") into targetPdfPath.
     * Returns the new page count.
     */
    public int extractPageRange(Path sourcePdfPath, Path targetPdfPath, String pageRange) {
        try (PDDocument source = Loader.loadPDF(sourcePdfPath.toFile())) {
            int totalPages = source.getNumberOfPages();
            List<Integer> selectedPages = PageRangeParser.parse(pageRange, totalPages);

            try (PDDocument target = new PDDocument()) {
                for (int pageNum : selectedPages) {
                    target.importPage(source.getPage(pageNum - 1));
                }
                target.save(targetPdfPath.toFile());
            }
            return selectedPages.size();
        } catch (IOException ex) {
            throw new ConversionException("Failed to extract requested page range from PDF: " + ex.getMessage(), ex);
        }
    }

    public Resource loadAsResource(Path path) {
        if (path == null || !Files.exists(path) || !Files.isReadable(path)) {
            throw new ConversionException("Output file is missing or unreadable.");
        }
        return new FileSystemResource(path);
    }
}
