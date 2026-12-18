package com.pdfutil.pdf.processor;

import com.pdfutil.pdf.processing.PdfProcessor;
import com.pdfutil.pdf.processing.ProcessingContext;
import com.pdfutil.pdf.processing.ProcessingException;
import com.pdfutil.pdf.processing.ProcessingResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class SplitPdfProcessor implements PdfProcessor {

    @Override
    public String getOperation() {
        return "SPLIT";
    }

    @Override
    public ProcessingResult process(ProcessingContext ctx, Map<String, Object> parameters)
            throws ProcessingException {
        long start = System.currentTimeMillis();
        String mode = (String) parameters.getOrDefault("mode", "FIXED_RANGE");
        int every = parameters.containsKey("every")
            ? ((Number) parameters.get("every")).intValue() : 1;

        Path inputPath = ctx.getInputPaths().get(0);
        List<Path> outputs = new ArrayList<>();

        try (PDDocument doc = Loader.loadPDF(inputPath.toFile())) {
            int totalPages = doc.getNumberOfPages();
            ctx.reportProgress(10);

            if ("FIXED_RANGE".equals(mode)) {
                int part = 0;
                for (int startPage = 0; startPage < totalPages; startPage += every) {
                    if (ctx.isCancelled()) throw new ProcessingException("CANCELLED", "Job cancelled");
                    int endPage = Math.min(startPage + every, totalPages);
                    Path out = ctx.getOutputDirectory().resolve("part_" + (++part) + ".pdf");
                    try (PDDocument partDoc = new PDDocument()) {
                        for (int p = startPage; p < endPage; p++) {
                            partDoc.addPage(doc.getPage(p));
                        }
                        partDoc.save(out.toFile());
                    }
                    outputs.add(out);
                    ctx.reportProgress(10 + (int) ((double) endPage / totalPages * 85));
                }
            } else {
                for (int p = 0; p < totalPages; p++) {
                    if (ctx.isCancelled()) throw new ProcessingException("CANCELLED", "Job cancelled");
                    Path out = ctx.getOutputDirectory().resolve("page_" + (p + 1) + ".pdf");
                    try (PDDocument singlePage = new PDDocument()) {
                        singlePage.addPage(doc.getPage(p));
                        singlePage.save(out.toFile());
                    }
                    outputs.add(out);
                    ctx.reportProgress(10 + (int) ((double) (p + 1) / totalPages * 85));
                }
            }

            ctx.reportProgress(100);
            log.info("[{}] Split PDF into {} parts", ctx.getCorrelationId(), outputs.size());
            return ProcessingResult.of(outputs, System.currentTimeMillis() - start);
        } catch (IOException e) {
            throw new ProcessingException("SPLIT_FAILED", "Failed to split PDF: " + e.getMessage(), e);
        }
    }
}
