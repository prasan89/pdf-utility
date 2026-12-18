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
public class UnlockPdfProcessor implements PdfProcessor {

    @Override
    public String getOperation() {
        return "UNLOCK";
    }

    @Override
    public ProcessingResult process(ProcessingContext ctx, Map<String, Object> parameters)
            throws ProcessingException {
        long start = System.currentTimeMillis();
        String password = (String) parameters.getOrDefault("password", "");

        Path inputPath = ctx.getInputPaths().get(0);
        Path outputPath = ctx.getOutputDirectory().resolve("unlocked.pdf");

        try (PDDocument doc = Loader.loadPDF(inputPath.toFile(), password)) {
            doc.setAllSecurityToBeRemoved(true);
            doc.save(outputPath.toFile());
            ctx.reportProgress(100);
            return ProcessingResult.of(outputPath, System.currentTimeMillis() - start);
        } catch (IOException e) {
            if (e.getMessage() != null && e.getMessage().contains("password")) {
                throw new ProcessingException("WRONG_PASSWORD", "Incorrect password");
            }
            throw new ProcessingException("UNLOCK_FAILED", "Failed to unlock PDF: " + e.getMessage(), e);
        }
    }
}
