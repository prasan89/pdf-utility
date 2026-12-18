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

class DeletePagesPdfProcessorTest {

    @TempDir
    Path tempDir;

    @Test
    void deleteFirstPage_resultHasFewerPages() throws Exception {
        Path input = createTestPdf(tempDir, "input.pdf", 3);
        Path outputDir = tempDir.resolve("out");
        Files.createDirectories(outputDir);

        DeletePagesPdfProcessor processor = new DeletePagesPdfProcessor();
        ProcessingResult result = processor.process(
            buildCtx(input, outputDir), Map.of("pages", List.of(1)));

        try (PDDocument doc = Loader.loadPDF(result.getOutputFiles().get(0).toFile())) {
            assertThat(doc.getNumberOfPages()).isEqualTo(2);
        }
    }

    @Test
    void deleteAllPages_throwsProcessingException() {
        assertThatThrownBy(() -> {
            Path input = createTestPdf(tempDir, "input.pdf", 2);
            Path outputDir = tempDir.resolve("out");
            Files.createDirectories(outputDir);
            DeletePagesPdfProcessor processor = new DeletePagesPdfProcessor();
            processor.process(buildCtx(input, outputDir), Map.of("pages", List.of(1, 2)));
        }).isInstanceOf(ProcessingException.class);
    }

    @Test
    void missingPagesParameter_throwsProcessingException() {
        assertThatThrownBy(() -> {
            Path input = createTestPdf(tempDir, "input.pdf", 2);
            Path outputDir = tempDir.resolve("out");
            Files.createDirectories(outputDir);
            new DeletePagesPdfProcessor().process(buildCtx(input, outputDir), Map.of());
        }).isInstanceOf(ProcessingException.class);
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
            .operation("DELETE_PAGES").inputPaths(List.of(input)).outputDirectory(outputDir)
            .maxProcessingTimeSeconds(60).build();
    }
}
