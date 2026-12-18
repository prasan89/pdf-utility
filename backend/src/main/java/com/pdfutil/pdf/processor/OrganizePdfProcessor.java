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
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class OrganizePdfProcessor implements PdfProcessor {

    @Override
    public String getOperation() {
        return "ORGANIZE";
    }

    @Override
    @SuppressWarnings("unchecked")
    public ProcessingResult process(ProcessingContext ctx, Map<String, Object> parameters)
            throws ProcessingException {
        long start = System.currentTimeMillis();
        List<Integer> pageOrder = (List<Integer>) parameters.get("pageOrder");
        if (pageOrder == null || pageOrder.isEmpty()) {
            throw new ProcessingException("MISSING_PARAMETER", "pageOrder parameter is required");
        }

        Path inputPath = ctx.getInputPaths().get(0);
        Path outputPath = ctx.getOutputDirectory().resolve("organized.pdf");

        try (PDDocument source = Loader.loadPDF(inputPath.toFile())) {
            int totalPages = source.getNumberOfPages();
            try (PDDocument result = new PDDocument()) {
                for (int i = 0; i < pageOrder.size(); i++) {
                    int pageNum = pageOrder.get(i) - 1;
                    if (pageNum < 0 || pageNum >= totalPages) {
                        throw new ProcessingException("INVALID_PAGE", "Invalid page number: " + (pageNum + 1));
                    }
                    result.addPage(source.getPage(pageNum));
                    ctx.reportProgress(10 + (int) ((double)(i + 1) / pageOrder.size() * 85));
                }
                result.save(outputPath.toFile());
            }
            ctx.reportProgress(100);
            return ProcessingResult.of(outputPath, System.currentTimeMillis() - start);
        } catch (IOException e) {
            throw new ProcessingException("ORGANIZE_FAILED", "Failed to organize pages: " + e.getMessage(), e);
        }
    }
}
