package com.pdfutil.pdf.processor;

import com.pdfutil.pdf.processing.PdfProcessor;
import com.pdfutil.pdf.processing.ProcessingContext;
import com.pdfutil.pdf.processing.ProcessingException;
import com.pdfutil.pdf.processing.ProcessingResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class ProtectPdfProcessor implements PdfProcessor {

    @Override
    public String getOperation() {
        return "PROTECT";
    }

    @Override
    public ProcessingResult process(ProcessingContext ctx, Map<String, Object> parameters)
            throws ProcessingException {
        long start = System.currentTimeMillis();
        String userPassword = (String) parameters.getOrDefault("userPassword", "");
        String ownerPassword = (String) parameters.getOrDefault("ownerPassword", userPassword + "_owner");
        @SuppressWarnings("unchecked")
        List<String> permissions = (List<String>) parameters.get("permissions");

        Path inputPath = ctx.getInputPaths().get(0);
        Path outputPath = ctx.getOutputDirectory().resolve("protected.pdf");

        try (PDDocument doc = Loader.loadPDF(inputPath.toFile())) {
            AccessPermission ap = new AccessPermission();
            ap.setCanPrint(permissions == null || permissions.contains("PRINT"));
            ap.setCanExtractContent(permissions == null || permissions.contains("COPY"));
            ap.setCanModify(false);

            StandardProtectionPolicy policy = new StandardProtectionPolicy(ownerPassword, userPassword, ap);
            policy.setEncryptionKeyLength(256);

            doc.protect(policy);
            doc.save(outputPath.toFile());
            ctx.reportProgress(100);
            return ProcessingResult.of(outputPath, System.currentTimeMillis() - start);
        } catch (IOException e) {
            throw new ProcessingException("PROTECT_FAILED", "Failed to protect PDF: " + e.getMessage(), e);
        }
    }
}
