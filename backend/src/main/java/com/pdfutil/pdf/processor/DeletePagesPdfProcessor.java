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
import java.util.Set;
import java.util.stream.Collectors;

@Component
@Slf4j
public class DeletePagesPdfProcessor implements PdfProcessor {

    @Override
    public String getOperation() {
        return "DELETE_PAGES";
    }

    @Override
    public ProcessingResult process(ProcessingContext ctx, Map<String, Object> parameters)
            throws ProcessingException {
        long start = System.currentTimeMillis();
        @SuppressWarnings("unchecked")
        List<Integer> pagesToDelete = (List<Integer>) parameters.get("pages");
        if (pagesToDelete == null || pagesToDelete.isEmpty()) {
            throw new ProcessingException("MISSING_PARAMETER", "pages parameter is required");
        }

        Set<Integer> deleteSet = pagesToDelete.stream()
            .map(p -> p - 1)
            .collect(Collectors.toSet());

        Path inputPath = ctx.getInputPaths().get(0);
        Path outputPath = ctx.getOutputDirectory().resolve("result.pdf");

        try (PDDocument doc = Loader.loadPDF(inputPath.toFile())) {
            int totalPages = doc.getNumberOfPages();
            for (int i = totalPages - 1; i >= 0; i--) {
                if (deleteSet.contains(i)) {
                    doc.removePage(i);
                }
            }
            if (doc.getNumberOfPages() == 0) {
                throw new ProcessingException("EMPTY_RESULT", "Cannot delete all pages from a PDF");
            }
            doc.save(outputPath.toFile());
            ctx.reportProgress(100);
            return ProcessingResult.of(outputPath, System.currentTimeMillis() - start);
        } catch (IOException e) {
            throw new ProcessingException("DELETE_PAGES_FAILED", "Failed to delete pages: " + e.getMessage(), e);
        }
    }
}
