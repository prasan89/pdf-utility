package com.pdfutil.pdf.processing;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@Slf4j
public class ProcessorRegistry {

    private final Map<String, PdfProcessor> processors;

    public ProcessorRegistry(List<PdfProcessor> processorList) {
        this.processors = processorList.stream()
            .collect(Collectors.toMap(PdfProcessor::getOperation, Function.identity()));
        log.info("Registered {} PDF processors: {}", processors.size(), processors.keySet());
    }

    public PdfProcessor getProcessor(String operation) {
        PdfProcessor processor = processors.get(operation);
        if (processor == null) {
            throw new IllegalArgumentException("No processor found for operation: " + operation);
        }
        return processor;
    }

    public boolean supports(String operation) {
        return processors.containsKey(operation);
    }
}
