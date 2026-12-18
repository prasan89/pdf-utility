package com.pdfutil.pdf.processor;

import com.pdfutil.pdf.processing.PdfProcessor;
import com.pdfutil.pdf.processing.ProcessingContext;
import com.pdfutil.pdf.processing.ProcessingException;
import com.pdfutil.pdf.processing.ProcessingResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class PdfToImageProcessor implements PdfProcessor {

    @Override
    public String getOperation() {
        return "PDF_TO_JPG";
    }

    @Override
    public ProcessingResult process(ProcessingContext ctx, Map<String, Object> parameters)
            throws ProcessingException {
        long start = System.currentTimeMillis();
        int dpi = parameters.containsKey("dpi") ? ((Number) parameters.get("dpi")).intValue() : 150;
        float scale = dpi / 72.0f;

        Path inputPath = ctx.getInputPaths().get(0);
        List<Path> outputs = new ArrayList<>();

        try (PDDocument doc = Loader.loadPDF(inputPath.toFile())) {
            PDFRenderer renderer = new PDFRenderer(doc);
            int totalPages = doc.getNumberOfPages();

            for (int i = 0; i < totalPages; i++) {
                if (ctx.isCancelled()) throw new ProcessingException("CANCELLED", "Job cancelled");
                BufferedImage image = renderer.renderImage(i, scale, ImageType.RGB);
                Path out = ctx.getOutputDirectory().resolve("page_" + (i + 1) + ".jpeg");
                ImageIO.write(image, "JPEG", out.toFile());
                outputs.add(out);
                ctx.reportProgress(10 + (int) ((double)(i + 1) / totalPages * 85));
            }

            ctx.reportProgress(100);
            return ProcessingResult.of(outputs, System.currentTimeMillis() - start);
        } catch (IOException e) {
            throw new ProcessingException("PDF_TO_IMAGE_FAILED", "Failed to convert PDF to images: " + e.getMessage(), e);
        }
    }
}
