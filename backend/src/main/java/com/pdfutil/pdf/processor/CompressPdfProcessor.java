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
public class CompressPdfProcessor implements PdfProcessor {

    @Override
    public String getOperation() {
        return "COMPRESS";
    }

    @Override
    public ProcessingResult process(ProcessingContext ctx, Map<String, Object> parameters)
            throws ProcessingException {
        long start = System.currentTimeMillis();
        String quality = (String) parameters.getOrDefault("quality", "RECOMMENDED");

        String pdfsetting = switch (quality) {
            case "LOW" -> "/printer";
            case "EXTREME" -> "/screen";
            default -> "/ebook";
        };

        Path inputPath = ctx.getInputPaths().get(0);
        Path outputPath = ctx.getOutputDirectory().resolve("compressed.pdf");

        ctx.reportProgress(10);

        if (isGhostscriptAvailable()) {
            try {
                runGhostscript(inputPath, outputPath, pdfsetting, ctx);
                ctx.reportProgress(100);
                return ProcessingResult.of(outputPath, System.currentTimeMillis() - start);
            } catch (Exception e) {
                log.warn("[{}] Ghostscript failed, falling back to PDFBox: {}", ctx.getCorrelationId(), e.getMessage());
            }
        }

        try (PDDocument doc = Loader.loadPDF(inputPath.toFile())) {
            ctx.reportProgress(50);
            doc.save(outputPath.toFile());
            ctx.reportProgress(100);
            return ProcessingResult.of(outputPath, System.currentTimeMillis() - start);
        } catch (IOException e) {
            throw new ProcessingException("COMPRESS_FAILED", "Failed to compress PDF: " + e.getMessage(), e);
        }
    }

    private boolean isGhostscriptAvailable() {
        try {
            Process p = new ProcessBuilder("gs", "--version").start();
            return p.waitFor(5, TimeUnit.SECONDS) && p.exitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    private void runGhostscript(Path input, Path output, String pdfSetting, ProcessingContext ctx)
            throws ProcessingException {
        try {
            List<String> cmd = List.of(
                "gs",
                "-sDEVICE=pdfwrite",
                "-dCompatibilityLevel=1.4",
                "-dPDFSETTINGS=" + pdfSetting,
                "-dNOPAUSE", "-dBATCH", "-dQUIET",
                "-sOutputFile=" + output.toAbsolutePath(),
                input.toAbsolutePath().toString()
            );

            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(true);
            Process process = pb.start();

            ctx.reportProgress(30);

            boolean finished = process.waitFor(ctx.getMaxProcessingTimeSeconds(), TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new ProcessingException("TIMEOUT", "Ghostscript timed out");
            }
            if (process.exitValue() != 0) {
                String error = new String(process.getInputStream().readAllBytes());
                throw new ProcessingException("GS_ERROR", "Ghostscript error: " + error);
            }
            ctx.reportProgress(90);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ProcessingException("INTERRUPTED", "Processing interrupted");
        } catch (IOException e) {
            throw new ProcessingException("GS_IO_ERROR", "Ghostscript I/O error: " + e.getMessage(), e);
        }
    }
}
