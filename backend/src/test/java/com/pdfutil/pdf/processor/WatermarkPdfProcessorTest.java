package com.pdfutil.pdf.processor;

import com.pdfutil.pdf.processing.ProcessingContext;
import com.pdfutil.pdf.processing.ProcessingException;
import com.pdfutil.pdf.processing.ProcessingResult;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

class WatermarkPdfProcessorTest {

    @TempDir
    Path tempDir;

    @Test
    void watermark_producesValidPdf() throws Exception {
        Path input = createTestPdf(tempDir, "input.pdf", 2);
        Path outputDir = tempDir.resolve("out");
        Files.createDirectories(outputDir);

        WatermarkPdfProcessor processor = new WatermarkPdfProcessor();
        ProcessingResult result = processor.process(
            buildCtx(input, outputDir),
            Map.of("text", "DRAFT", "opacity", 0.3, "rotation", -45.0));

        assertThat(result.getOutputFiles()).hasSize(1);
        Path out = result.getOutputFiles().get(0);
        assertThat(Files.size(out)).isGreaterThan(100);

        try (PDDocument doc = Loader.loadPDF(out.toFile())) {
            assertThat(doc.getNumberOfPages()).isEqualTo(2);
        }
    }

    @Test
    void watermarkWithCustomFontSize_succeeds() throws Exception {
        Path input = createTestPdf(tempDir, "input.pdf", 1);
        Path outputDir = tempDir.resolve("out");
        Files.createDirectories(outputDir);

        WatermarkPdfProcessor processor = new WatermarkPdfProcessor();
        ProcessingResult result = processor.process(
            buildCtx(input, outputDir),
            Map.of("text", "CONFIDENTIAL", "fontSize", 80.0));

        assertThat(Files.exists(result.getOutputFiles().get(0))).isTrue();
    }

    private static Path createTestPdf(Path dir, String filename, int pageCount) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            for (int i = 0; i < pageCount; i++) doc.addPage(new PDPage());
            Path path = dir.resolve(filename);
            doc.save(path.toFile());
            return path;
        }
    }

    private static ProcessingContext buildCtx(Path input, Path outputDir) {
        return ProcessingContext.builder()
            .jobId(UUID.randomUUID()).correlationId(UUID.randomUUID()).userId(UUID.randomUUID())
            .operation("WATERMARK").inputPaths(List.of(input)).outputDirectory(outputDir)
            .maxProcessingTimeSeconds(60).build();
    }
}
