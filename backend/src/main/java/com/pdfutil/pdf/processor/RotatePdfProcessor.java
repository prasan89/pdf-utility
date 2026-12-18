package com.pdfutil.pdf.processor;

import com.pdfutil.pdf.processing.PdfProcessor;
import com.pdfutil.pdf.processing.ProcessingContext;
import com.pdfutil.pdf.processing.ProcessingException;
import com.pdfutil.pdf.processing.ProcessingResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class RotatePdfProcessor implements PdfProcessor {

    @Override
    public String getOperation() {
        return "ROTATE";
    }

    @Override
    public ProcessingResult process(ProcessingContext ctx, Map<String, Object> parameters)
            throws ProcessingException {
        long start = System.currentTimeMillis();
        int degrees = parameters.containsKey("degrees")
            ? ((Number) parameters.get("degrees")).intValue() : 90;
        @SuppressWarnings("unchecked")
        List<Integer> pagesToRotate = (List<Integer>) parameters.get("pages");

        degrees = ((degrees % 360) + 360) % 360;
        if (degrees % 90 != 0) {
            throw new ProcessingException("INVALID_ROTATION", "Rotation must be a multiple of 90 degrees");
        }

        Path inputPath = ctx.getInputPaths().get(0);
        Path outputPath = ctx.getOutputDirectory().resolve("rotated.pdf");

        try (PDDocument doc = Loader.loadPDF(inputPath.toFile())) {
            int totalPages = doc.getNumberOfPages();
            for (int i = 0; i < totalPages; i++) {
                PDPage page = doc.getPage(i);
                if (pagesToRotate == null || pagesToRotate.contains(i + 1)) {
                    int current = page.getRotation();
                    page.setRotation((current + degrees) % 360);
                }
                ctx.reportProgress(10 + (int) ((double) (i + 1) / totalPages * 85));
            }
            doc.save(outputPath.toFile());
            ctx.reportProgress(100);
            return ProcessingResult.of(outputPath, System.currentTimeMillis() - start);
        } catch (IOException e) {
            throw new ProcessingException("ROTATE_FAILED", "Failed to rotate PDF: " + e.getMessage(), e);
        }
    }
}
