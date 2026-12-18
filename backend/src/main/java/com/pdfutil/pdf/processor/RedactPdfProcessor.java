package com.pdfutil.pdf.processor;

import com.pdfutil.pdf.processing.PdfProcessor;
import com.pdfutil.pdf.processing.ProcessingContext;
import com.pdfutil.pdf.processing.ProcessingException;
import com.pdfutil.pdf.processing.ProcessingResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class RedactPdfProcessor implements PdfProcessor {

    @Override
    public String getOperation() {
        return "REDACT";
    }

    @Override
    @SuppressWarnings("unchecked")
    public ProcessingResult process(ProcessingContext ctx, Map<String, Object> parameters)
            throws ProcessingException {
        long start = System.currentTimeMillis();
        List<Map<String, Object>> regions = (List<Map<String, Object>>) parameters.get("regions");

        Path inputPath = ctx.getInputPaths().get(0);
        Path outputPath = ctx.getOutputDirectory().resolve("redacted.pdf");

        try (PDDocument doc = Loader.loadPDF(inputPath.toFile())) {
            if (regions != null) {
                for (Map<String, Object> region : regions) {
                    int pageNum = ((Number) region.get("page")).intValue() - 1;
                    if (pageNum < 0 || pageNum >= doc.getNumberOfPages()) continue;

                    PDPage page = doc.getPage(pageNum);
                    float x = ((Number) region.get("x")).floatValue();
                    float y = ((Number) region.get("y")).floatValue();
                    float width = ((Number) region.get("width")).floatValue();
                    float height = ((Number) region.get("height")).floatValue();

                    try (PDPageContentStream cs = new PDPageContentStream(
                            doc, page, PDPageContentStream.AppendMode.APPEND, true, true)) {
                        cs.setNonStrokingColor(Color.BLACK);
                        cs.addRect(x, y, width, height);
                        cs.fill();
                    }
                }
            }
            doc.save(outputPath.toFile());
            ctx.reportProgress(100);
            return ProcessingResult.of(outputPath, System.currentTimeMillis() - start);
        } catch (IOException e) {
            throw new ProcessingException("REDACT_FAILED", "Failed to redact PDF: " + e.getMessage(), e);
        }
    }
}
