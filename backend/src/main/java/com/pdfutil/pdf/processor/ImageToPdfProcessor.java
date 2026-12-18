package com.pdfutil.pdf.processor;

import com.pdfutil.pdf.processing.PdfProcessor;
import com.pdfutil.pdf.processing.ProcessingContext;
import com.pdfutil.pdf.processing.ProcessingException;
import com.pdfutil.pdf.processing.ProcessingResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class ImageToPdfProcessor implements PdfProcessor {

    @Override
    public String getOperation() {
        return "JPG_TO_PDF";
    }

    @Override
    public ProcessingResult process(ProcessingContext ctx, Map<String, Object> parameters)
            throws ProcessingException {
        long start = System.currentTimeMillis();
        Path outputPath = ctx.getOutputDirectory().resolve("images.pdf");
        List<Path> inputs = ctx.getInputPaths();

        try (PDDocument doc = new PDDocument()) {
            for (int i = 0; i < inputs.size(); i++) {
                if (ctx.isCancelled()) throw new ProcessingException("CANCELLED", "Job cancelled");
                PDImageXObject image = PDImageXObject.createFromFile(inputs.get(i).toString(), doc);
                PDRectangle pageSize = new PDRectangle(image.getWidth(), image.getHeight());
                PDPage page = new PDPage(pageSize);
                doc.addPage(page);

                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    cs.drawImage(image, 0, 0, image.getWidth(), image.getHeight());
                }
                ctx.reportProgress(10 + (int) ((double)(i + 1) / inputs.size() * 85));
            }
            doc.save(outputPath.toFile());
            ctx.reportProgress(100);
            return ProcessingResult.of(outputPath, System.currentTimeMillis() - start);
        } catch (IOException e) {
            throw new ProcessingException("IMAGE_TO_PDF_FAILED", "Failed to convert images: " + e.getMessage(), e);
        }
    }
}
