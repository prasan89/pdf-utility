package com.pdfutil.pdf.processor;

import com.pdfutil.pdf.processing.ProcessingContext;
import com.pdfutil.pdf.processing.ProcessorRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.*;

class ProcessorRegistryTest {

    @Test
    void registry_containsAllExpectedOperations() {
        ProcessorRegistry registry = new ProcessorRegistry(List.of(
            new MergePdfProcessor(),
            new SplitPdfProcessor(),
            new RotatePdfProcessor(),
            new CompressPdfProcessor(),
            new DeletePagesPdfProcessor(),
            new ExtractPagesPdfProcessor(),
            new WatermarkPdfProcessor(),
            new ProtectPdfProcessor(),
            new UnlockPdfProcessor(),
            new OrganizePdfProcessor(),
            new RedactPdfProcessor(),
            new RepairPdfProcessor(),
            new ImageToPdfProcessor(),
            new PdfToImageProcessor(),
            new PdfToPngProcessor()
        ));

        assertThat(registry.supports("MERGE")).isTrue();
        assertThat(registry.supports("SPLIT")).isTrue();
        assertThat(registry.supports("ROTATE")).isTrue();
        assertThat(registry.supports("COMPRESS")).isTrue();
        assertThat(registry.supports("DELETE_PAGES")).isTrue();
        assertThat(registry.supports("EXTRACT_PAGES")).isTrue();
        assertThat(registry.supports("WATERMARK")).isTrue();
        assertThat(registry.supports("PROTECT")).isTrue();
        assertThat(registry.supports("UNLOCK")).isTrue();
        assertThat(registry.supports("ORGANIZE")).isTrue();
        assertThat(registry.supports("REDACT")).isTrue();
        assertThat(registry.supports("REPAIR")).isTrue();
        assertThat(registry.supports("JPG_TO_PDF")).isTrue();
        assertThat(registry.supports("PDF_TO_JPG")).isTrue();
        assertThat(registry.supports("PDF_TO_PNG")).isTrue();
    }

    @Test
    void registry_unknownOperation_throwsIllegalArgumentException() {
        ProcessorRegistry registry = new ProcessorRegistry(List.of(new MergePdfProcessor()));

        assertThatThrownBy(() -> registry.getProcessor("NONEXISTENT"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("NONEXISTENT");
    }

    @Test
    void processingContext_progressReporter_isCalled() {
        AtomicInteger reportedProgress = new AtomicInteger(-1);

        ProcessingContext ctx = ProcessingContext.builder()
            .jobId(java.util.UUID.randomUUID())
            .correlationId(java.util.UUID.randomUUID())
            .userId(java.util.UUID.randomUUID())
            .operation("MERGE")
            .inputPaths(List.of())
            .outputDirectory(java.nio.file.Path.of("/tmp"))
            .maxProcessingTimeSeconds(60)
            .progressReporter(reportedProgress::set)
            .build();

        ctx.reportProgress(42);
        assertThat(reportedProgress.get()).isEqualTo(42);

        ctx.reportProgress(150); // should clamp to 100
        assertThat(reportedProgress.get()).isEqualTo(100);

        ctx.reportProgress(-10); // should clamp to 0
        assertThat(reportedProgress.get()).isEqualTo(0);
    }

    @Test
    void processingContext_cancellationCheck_works() {
        ProcessingContext cancelledCtx = ProcessingContext.builder()
            .jobId(java.util.UUID.randomUUID()).correlationId(java.util.UUID.randomUUID())
            .userId(java.util.UUID.randomUUID()).operation("MERGE")
            .inputPaths(List.of()).outputDirectory(java.nio.file.Path.of("/tmp"))
            .maxProcessingTimeSeconds(60).cancellationCheck(() -> true).build();

        assertThat(cancelledCtx.isCancelled()).isTrue();

        ProcessingContext activeCtx = ProcessingContext.builder()
            .jobId(java.util.UUID.randomUUID()).correlationId(java.util.UUID.randomUUID())
            .userId(java.util.UUID.randomUUID()).operation("MERGE")
            .inputPaths(List.of()).outputDirectory(java.nio.file.Path.of("/tmp"))
            .maxProcessingTimeSeconds(60).cancellationCheck(() -> false).build();

        assertThat(activeCtx.isCancelled()).isFalse();
    }
}
