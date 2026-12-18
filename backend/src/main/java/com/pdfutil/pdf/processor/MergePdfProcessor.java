package com.pdfutil.pdf.processor;

import com.pdfutil.pdf.processing.PdfProcessor;
import com.pdfutil.pdf.processing.ProcessingContext;
import com.pdfutil.pdf.processing.ProcessingException;
import com.pdfutil.pdf.processing.ProcessingResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.multipdf.PDFMergerUtility;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

@Component
@Slf4j
public class MergePdfProcessor implements PdfProcessor {

    @Override
    public String getOperation() {
        return "MERGE";
    }

    @Override
    public ProcessingResult process(ProcessingContext ctx, Map<String, Object> parameters)
            throws ProcessingException {
        long start = System.currentTimeMillis();
        String outputFilename = (String) parameters.getOrDefault("outputFilename", "merged.pdf");
        Path outputPath = ctx.getOutputDirectory().resolve(outputFilename);

        ctx.reportProgress(5);

        PDFMergerUtility merger = new PDFMergerUtility();
        merger.setDestinationFileName(outputPath.toString());

        int fileCount = ctx.getInputPaths().size();
        if (fileCount == 0) {
            throw new ProcessingException("NO_INPUT_FILES", "At least one PDF file is required for merge");
        }
        try {
            for (int i = 0; i < fileCount; i++) {
                if (ctx.isCancelled()) throw new ProcessingException("CANCELLED", "Job cancelled");
                merger.addSource(ctx.getInputPaths().get(i).toFile());
                ctx.reportProgress(5 + (int) ((i + 1.0) / fileCount * 80));
            }
            merger.mergeDocuments(null);
            ctx.reportProgress(100);
            log.info("[{}] Merged {} PDFs → {}", ctx.getCorrelationId(), fileCount, outputFilename);
            return ProcessingResult.of(outputPath, System.currentTimeMillis() - start);
        } catch (IOException e) {
            throw new ProcessingException("MERGE_FAILED", "Failed to merge PDFs: " + e.getMessage(), e);
        }
    }
}
