package com.pdfutil.pdf.processor;

import com.pdfutil.pdf.processing.ProcessingContext;
import com.pdfutil.pdf.processing.ProcessingException;
import com.pdfutil.pdf.processing.ProcessingResult;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

class SplitPdfProcessorTest {

    private SplitPdfProcessor processor;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        processor = new SplitPdfProcessor();
    }

    @Test
    void splitByPage_produces5FilesFor5PagePdf() throws Exception {
        Path input = createTestPdf(tempDir, "input.pdf", 5);
        Path outputDir = tempDir.resolve("out");
        Files.createDirectories(outputDir);

        ProcessingContext ctx = buildCtx(input, outputDir);
        ProcessingResult result = processor.process(ctx, Map.of("mode", "BY_PAGES"));

        assertThat(result.getOutputFiles()).hasSize(5);
        for (Path p : result.getOutputFiles()) {
            assertThat(Files.exists(p)).isTrue();
            try (PDDocument doc = org.apache.pdfbox.Loader.loadPDF(p.toFile())) {
                assertThat(doc.getNumberOfPages()).isEqualTo(1);
            }
        }
    }

    @Test
    void splitFixedRange_every2Pages_produces3FilesFor5PagePdf() throws Exception {
        Path input = createTestPdf(tempDir, "input.pdf", 5);
        Path outputDir = tempDir.resolve("out");
        Files.createDirectories(outputDir);

        ProcessingContext ctx = buildCtx(input, outputDir);
        ProcessingResult result = processor.process(ctx, Map.of("mode", "FIXED_RANGE", "every", 2));

        assertThat(result.getOutputFiles()).hasSize(3);
    }

    @Test
    void splitCancellation_throwsProcessingException() {
        assertThatThrownBy(() -> {
            Path input = createTestPdf(tempDir, "input.pdf", 10);
            Path outputDir = tempDir.resolve("out");
            Files.createDirectories(outputDir);

            ProcessingContext ctx = ProcessingContext.builder()
                .jobId(UUID.randomUUID())
                .correlationId(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .operation("SPLIT")
                .inputPaths(List.of(input))
                .outputDirectory(outputDir)
                .maxProcessingTimeSeconds(60)
                .cancellationCheck(() -> true) // always cancelled
                .build();

            processor.process(ctx, Map.of("mode", "BY_PAGES"));
        }).isInstanceOf(ProcessingException.class)
            .hasMessageContaining("cancelled");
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
            .jobId(UUID.randomUUID())
            .correlationId(UUID.randomUUID())
            .userId(UUID.randomUUID())
            .operation("SPLIT")
            .inputPaths(List.of(input))
            .outputDirectory(outputDir)
            .maxProcessingTimeSeconds(60)
            .build();
    }
}
