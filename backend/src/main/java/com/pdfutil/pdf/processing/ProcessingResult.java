package com.pdfutil.pdf.processing;

import lombok.Builder;
import lombok.Getter;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

@Builder
@Getter
public class ProcessingResult {
    private final List<Path> outputFiles;
    private final Map<String, Object> metadata;
    private final long processingMs;

    public static ProcessingResult of(Path output, long ms) {
        return ProcessingResult.builder()
            .outputFiles(List.of(output))
            .metadata(Map.of())
            .processingMs(ms)
            .build();
    }

    public static ProcessingResult of(List<Path> outputs, long ms) {
        return ProcessingResult.builder()
            .outputFiles(outputs)
            .metadata(Map.of())
            .processingMs(ms)
            .build();
    }
}
