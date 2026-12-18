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
import java.util.concurrent.TimeUnit;

@Component
@Slf4j
public class RepairPdfProcessor implements PdfProcessor {

    @Override
    public String getOperation() {
        return "REPAIR";
    }

    @Override
    public ProcessingResult process(ProcessingContext ctx, Map<String, Object> parameters)
            throws ProcessingException {
        long start = System.currentTimeMillis();
        Path inputPath = ctx.getInputPaths().get(0);
        Path outputPath = ctx.getOutputDirectory().resolve("repaired.pdf");

        ctx.reportProgress(10);

        if (tryQpdfRepair(inputPath, outputPath, ctx)) {
            ctx.reportProgress(100);
            return ProcessingResult.of(outputPath, System.currentTimeMillis() - start);
        }

        try (PDDocument doc = Loader.loadPDF(inputPath.toFile())) {
            ctx.reportProgress(70);
            doc.save(outputPath.toFile());
            ctx.reportProgress(100);
            return ProcessingResult.of(outputPath, System.currentTimeMillis() - start);
        } catch (IOException e) {
            throw new ProcessingException("REPAIR_FAILED", "Cannot repair PDF: " + e.getMessage(), e);
        }
    }

    private boolean tryQpdfRepair(Path input, Path output, ProcessingContext ctx) {
        try {
            List<String> cmd = List.of(
                "qpdf",
                "--linearize",
                input.toAbsolutePath().toString(),
                output.toAbsolutePath().toString()
            );
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(true);
            Process process = pb.start();
            boolean finished = process.waitFor(ctx.getMaxProcessingTimeSeconds(), TimeUnit.SECONDS);
            ctx.reportProgress(60);
            return finished && process.exitValue() == 0;
        } catch (Exception e) {
            log.debug("qpdf not available or failed: {}", e.getMessage());
            return false;
        }
    }
}
