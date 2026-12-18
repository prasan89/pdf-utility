package com.pdfutil.pdf.processor;

import com.pdfutil.pdf.processing.PdfProcessor;
import com.pdfutil.pdf.processing.ProcessingContext;
import com.pdfutil.pdf.processing.ProcessingException;
import com.pdfutil.pdf.processing.ProcessingResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

@Component
@Slf4j
public class ExtractPagesPdfProcessor implements PdfProcessor {

    @Override
    public String getOperation() {
        return "EXTRACT_PAGES";
    }

    @Override
    public ProcessingResult process(ProcessingContext ctx, Map<String, Object> parameters)
            throws ProcessingException {
        long start = System.currentTimeMillis();
        int startPage = parameters.containsKey("startPage")
            ? ((Number) parameters.get("startPage")).intValue() - 1 : 0;
        int endPage = parameters.containsKey("endPage")
            ? ((Number) parameters.get("endPage")).intValue() : -1;

        Path inputPath = ctx.getInputPaths().get(0);
        Path outputPath = ctx.getOutputDirectory().resolve("extracted.pdf");

        try (PDDocument doc = Loader.loadPDF(inputPath.toFile())) {
            int totalPages = doc.getNumberOfPages();
            int end = (endPage == -1) ? totalPages : Math.min(endPage, totalPages);

            if (startPage < 0 || startPage >= totalPages || startPage >= end) {
                throw new ProcessingException("INVALID_PAGE_RANGE", "Invalid page range");
            }

            try (PDDocument extracted = new PDDocument()) {
                for (int i = startPage; i < end; i++) {
                    extracted.addPage(doc.getPage(i));
                    ctx.reportProgress(10 + (int) ((double)(i - startPage + 1) / (end - startPage) * 85));
                }
                extracted.save(outputPath.toFile());
            }
            ctx.reportProgress(100);
            return ProcessingResult.of(outputPath, System.currentTimeMillis() - start);
        } catch (IOException e) {
            throw new ProcessingException("EXTRACT_FAILED", "Failed to extract pages: " + e.getMessage(), e);
        }
    }
}
