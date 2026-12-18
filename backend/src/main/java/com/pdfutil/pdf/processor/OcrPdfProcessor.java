package com.pdfutil.pdf.processor;

import com.pdfutil.pdf.processing.PdfProcessor;
import com.pdfutil.pdf.processing.ProcessingContext;
import com.pdfutil.pdf.processing.ProcessingException;
import com.pdfutil.pdf.processing.ProcessingResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.multipdf.PDFMergerUtility;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * OCR processor using Tesseract 5.
 * Renders each PDF page to TIFF, runs Tesseract to produce searchable PDF.
 */
@Component
@Slf4j
public class OcrPdfProcessor implements PdfProcessor {

    @Override
    public String getOperation() {
        return "OCR";
    }

    @Override
    public ProcessingResult process(ProcessingContext ctx, Map<String, Object> parameters)
            throws ProcessingException {
        long start = System.currentTimeMillis();
        String language = (String) parameters.getOrDefault("language", "eng");
        if (!language.matches("[a-zA-Z0-9_+]{1,20}")) {
            throw new ProcessingException("INVALID_PARAMETER", "Invalid language code");
        }
        int dpi = parameters.containsKey("dpi") ? ((Number) parameters.get("dpi")).intValue() : 300;
        float scale = dpi / 72.0f;

        Path inputPath = ctx.getInputPaths().get(0);
        Path tempDir = ctx.getOutputDirectory().resolve("ocr_temp");
        try {
            Files.createDirectories(tempDir);
        } catch (IOException e) {
            throw new ProcessingException("OCR_SETUP_FAILED", "Failed to create temp dir: " + e.getMessage(), e);
        }
        List<Path> pagePdfs = new ArrayList<>();

        try (PDDocument doc = Loader.loadPDF(inputPath.toFile())) {
            PDFRenderer renderer = new PDFRenderer(doc);
            int totalPages = doc.getNumberOfPages();

            for (int i = 0; i < totalPages; i++) {
                if (ctx.isCancelled()) throw new ProcessingException("CANCELLED", "Job cancelled");

                BufferedImage image = renderer.renderImage(i, scale, ImageType.RGB);
                Path tiffPath = tempDir.resolve("page_" + i + ".tiff");
                ImageIO.write(image, "TIFF", tiffPath.toFile());

                Path pageOutput = tempDir.resolve("page_" + i);
                List<String> cmd = List.of(
                    "tesseract",
                    tiffPath.toAbsolutePath().toString(),
                    pageOutput.toAbsolutePath().toString(),
                    "-l", language,
                    "pdf"
                );

                ProcessBuilder pb = new ProcessBuilder(cmd);
                pb.redirectErrorStream(true);
                Process process = pb.start();
                boolean finished = process.waitFor(60, TimeUnit.SECONDS);
                if (!finished || process.exitValue() != 0) {
                    process.destroyForcibly();
                    throw new ProcessingException("TESSERACT_FAILED",
                        "Tesseract failed on page " + (i + 1));
                }

                pagePdfs.add(tempDir.resolve("page_" + i + ".pdf"));
                ctx.reportProgress(10 + (int) ((double)(i + 1) / totalPages * 70));
                Files.deleteIfExists(tiffPath);
            }
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            throw new ProcessingException("OCR_FAILED", "OCR failed: " + e.getMessage(), e);
        }

        Path outputPath = ctx.getOutputDirectory().resolve("ocr_result.pdf");
        try {
            PDFMergerUtility merger = new PDFMergerUtility();
            merger.setDestinationFileName(outputPath.toString());
            for (Path p : pagePdfs) {
                merger.addSource(p.toFile());
            }
            merger.mergeDocuments(null);
            ctx.reportProgress(100);
            return ProcessingResult.of(outputPath, System.currentTimeMillis() - start);
        } catch (IOException e) {
            throw new ProcessingException("OCR_MERGE_FAILED", "Failed to merge OCR pages: " + e.getMessage(), e);
        }
    }
}
