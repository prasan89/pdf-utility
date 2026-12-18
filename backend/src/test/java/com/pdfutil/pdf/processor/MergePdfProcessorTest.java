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

class MergePdfProcessorTest {

    private MergePdfProcessor processor;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        processor = new MergePdfProcessor();
    }

    @Test
    void mergeTwoPdfs_producesOutputWithCombinedPageCount() throws Exception {
        Path pdf1 = createTestPdf(tempDir, "a.pdf", 2);
        Path pdf2 = createTestPdf(tempDir, "b.pdf", 3);
        Path outputDir = tempDir.resolve("out");
        Files.createDirectories(outputDir);

        ProcessingContext ctx = buildCtx(List.of(pdf1, pdf2), outputDir);
        ProcessingResult result = processor.process(ctx, Map.of("outputFilename", "merged.pdf"));

        assertThat(result.getOutputFiles()).hasSize(1);
        Path merged = result.getOutputFiles().get(0);
        assertThat(Files.exists(merged)).isTrue();
        assertThat(Files.size(merged)).isGreaterThan(100);

        try (PDDocument doc = org.apache.pdfbox.Loader.loadPDF(merged.toFile())) {
            assertThat(doc.getNumberOfPages()).isEqualTo(5);
        }
    }

    @Test
    void mergeSinglePdf_succeeds() throws Exception {
        Path pdf1 = createTestPdf(tempDir, "single.pdf", 1);
        Path outputDir = tempDir.resolve("out");
        Files.createDirectories(outputDir);

        ProcessingContext ctx = buildCtx(List.of(pdf1), outputDir);
        ProcessingResult result = processor.process(ctx, Map.of());

        assertThat(result.getOutputFiles()).hasSize(1);
        assertThat(Files.exists(result.getOutputFiles().get(0))).isTrue();
    }

    @Test
    void mergeEmptyInputList_throwsProcessingException() {
        Path outputDir = tempDir.resolve("out");
        assertThatThrownBy(() -> {
            Files.createDirectories(outputDir);
            ProcessingContext ctx = buildCtx(List.of(), outputDir);
            processor.process(ctx, Map.of());
        }).isInstanceOf(ProcessingException.class);
    }

    private static Path createTestPdf(Path dir, String filename, int pageCount) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            for (int i = 0; i < pageCount; i++) {
                doc.addPage(new PDPage());
            }
            Path path = dir.resolve(filename);
            doc.save(path.toFile());
            return path;
        }
    }

    private static ProcessingContext buildCtx(List<Path> inputs, Path outputDir) {
        return ProcessingContext.builder()
            .jobId(UUID.randomUUID())
            .correlationId(UUID.randomUUID())
            .userId(UUID.randomUUID())
            .operation("MERGE")
            .inputPaths(inputs)
            .outputDirectory(outputDir)
            .maxProcessingTimeSeconds(60)
            .build();
    }
}
