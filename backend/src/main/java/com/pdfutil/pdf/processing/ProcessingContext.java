package com.pdfutil.pdf.processing;

import lombok.Builder;
import lombok.Getter;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

@Builder
@Getter
public class ProcessingContext {
    private final UUID jobId;
    private final UUID correlationId;
    private final UUID userId;
    private final String operation;
    private final List<Path> inputPaths;
    private final Path outputDirectory;
    private final Supplier<Boolean> cancellationCheck;
    private final Consumer<Integer> progressReporter;
    private final int maxProcessingTimeSeconds;

    public boolean isCancelled() {
        return cancellationCheck != null && Boolean.TRUE.equals(cancellationCheck.get());
    }

    public void reportProgress(int percent) {
        if (progressReporter != null) {
            progressReporter.accept(Math.min(100, Math.max(0, percent)));
        }
    }
}
