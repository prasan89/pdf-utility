package com.pdfutil.pdf.processor;

import com.pdfutil.pdf.processing.PdfProcessor;
import com.pdfutil.pdf.processing.ProcessingContext;
import com.pdfutil.pdf.processing.ProcessingException;
import com.pdfutil.pdf.processing.ProcessingResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Handles Office ↔ PDF conversions using LibreOffice headless.
 * Input files and output dir are UUID-named temp paths, never user-supplied.
 * The output format argument is a fixed string constant, never user input.
 */
@Component
@Slf4j
public class LibreOfficePdfProcessor implements PdfProcessor {

    @Override
    public String getOperation() {
        return "PDF_TO_WORD";
    }

    @Override
    public ProcessingResult process(ProcessingContext ctx, Map<String, Object> parameters)
            throws ProcessingException {
        long start = System.currentTimeMillis();
        String operation = getOperation();
        Path inputPath = ctx.getInputPaths().get(0);
        Path outputDir = ctx.getOutputDirectory();

        ctx.reportProgress(10);

        String outputFormat = switch (operation) {
            case "PDF_TO_WORD" -> "docx";
            case "PDF_TO_EXCEL" -> "xlsx";
            case "PDF_TO_POWERPOINT" -> "pptx";
            case "WORD_TO_PDF", "EXCEL_TO_PDF", "POWERPOINT_TO_PDF" -> "pdf";
            default -> throw new ProcessingException("UNSUPPORTED_OPERATION", "Unsupported: " + operation);
        };

        try {
            List<String> cmd = List.of(
                "libreoffice",
                "--headless",
                "--convert-to", outputFormat,
                "--outdir", outputDir.toAbsolutePath().toString(),
                inputPath.toAbsolutePath().toString()
            );

            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(true);
            pb.environment().put("HOME", System.getProperty("java.io.tmpdir"));

            ctx.reportProgress(20);
            Process process = pb.start();

            boolean finished = process.waitFor(ctx.getMaxProcessingTimeSeconds(), TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new ProcessingException("TIMEOUT", "LibreOffice conversion timed out");
            }

            String processOutput = new String(process.getInputStream().readAllBytes());
            if (process.exitValue() != 0) {
                throw new ProcessingException("CONVERSION_FAILED",
                    "LibreOffice failed: " + processOutput);
            }

            String inputName = inputPath.getFileName().toString();
            String baseName = inputName.contains(".")
                ? inputName.substring(0, inputName.lastIndexOf('.'))
                : inputName;
            Path outputFile = outputDir.resolve(baseName + "." + outputFormat);

            if (!Files.exists(outputFile)) {
                outputFile = Files.list(outputDir)
                    .filter(p -> p.toString().endsWith("." + outputFormat))
                    .findFirst()
                    .orElseThrow(() -> new ProcessingException("OUTPUT_NOT_FOUND",
                        "Conversion output not found"));
            }

            ctx.reportProgress(100);
            log.info("[{}] Converted {} to {}", ctx.getCorrelationId(), operation, outputFormat);
            return ProcessingResult.of(outputFile, System.currentTimeMillis() - start);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ProcessingException("INTERRUPTED", "Processing interrupted");
        } catch (IOException e) {
            throw new ProcessingException("LIBREOFFICE_IO_ERROR",
                "LibreOffice I/O error: " + e.getMessage(), e);
        }
    }
}
