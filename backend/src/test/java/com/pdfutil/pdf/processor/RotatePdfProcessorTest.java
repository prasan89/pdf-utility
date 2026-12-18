package com.pdfutil.pdf.processor;

import com.pdfutil.pdf.processing.ProcessingContext;
import com.pdfutil.pdf.processing.ProcessingException;
import com.pdfutil.pdf.processing.ProcessingResult;
import org.apache.pdfbox.Loader;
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

class RotatePdfProcessorTest {

    private RotatePdfProcessor processor;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        processor = new RotatePdfProcessor();
    }

    @Test
    void rotate90Degrees_allPages() throws Exception {
        Path input = createTestPdf(tempDir, "input.pdf", 3);
        Path outputDir = tempDir.resolve("out");
        Files.createDirectories(outputDir);

        ProcessingResult result = processor.process(buildCtx(input, outputDir), Map.of("degrees", 90));

        try (PDDocument doc = Loader.loadPDF(result.getOutputFiles().get(0).toFile())) {
            for (int i = 0; i < doc.getNumberOfPages(); i++) {
                assertThat(doc.getPage(i).getRotation()).isEqualTo(90);
            }
        }
    }

    @Test
    void rotate360Degrees_equivalentToNoRotation() throws Exception {
        Path input = createTestPdf(tempDir, "input.pdf", 1);
        Path outputDir = tempDir.resolve("out");
        Files.createDirectories(outputDir);

        ProcessingResult result = processor.process(buildCtx(input, outputDir), Map.of("degrees", 360));

        try (PDDocument doc = Loader.loadPDF(result.getOutputFiles().get(0).toFile())) {
            assertThat(doc.getPage(0).getRotation()).isEqualTo(0);
        }
    }

    @Test
    void rotateNonMultipleOf90_throwsProcessingException() {
        assertThatThrownBy(() -> {
            Path input = createTestPdf(tempDir, "input.pdf", 1);
            Path outputDir = tempDir.resolve("out");
            Files.createDirectories(outputDir);
            processor.process(buildCtx(input, outputDir), Map.of("degrees", 45));
        }).isInstanceOf(ProcessingException.class)
            .hasMessageContaining("multiple of 90");
    }

    @Test
    void rotateSpecificPage_onlyThatPageRotated() throws Exception {
        Path input = createTestPdf(tempDir, "input.pdf", 3);
        Path outputDir = tempDir.resolve("out");
        Files.createDirectories(outputDir);

        ProcessingResult result = processor.process(buildCtx(input, outputDir),
            Map.of("degrees", 90, "pages", List.of(2)));

        try (PDDocument doc = Loader.loadPDF(result.getOutputFiles().get(0).toFile())) {
            assertThat(doc.getPage(0).getRotation()).isEqualTo(0);
            assertThat(doc.getPage(1).getRotation()).isEqualTo(90);
            assertThat(doc.getPage(2).getRotation()).isEqualTo(0);
        }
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
            .operation("ROTATE").inputPaths(List.of(input)).outputDirectory(outputDir)
            .maxProcessingTimeSeconds(60).build();
    }
}
