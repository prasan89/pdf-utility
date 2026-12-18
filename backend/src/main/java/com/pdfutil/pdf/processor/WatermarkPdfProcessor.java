package com.pdfutil.pdf.processor;

import com.pdfutil.pdf.processing.PdfProcessor;
import com.pdfutil.pdf.processing.ProcessingContext;
import com.pdfutil.pdf.processing.ProcessingException;
import com.pdfutil.pdf.processing.ProcessingResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import org.apache.pdfbox.util.Matrix;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

@Component
@Slf4j
public class WatermarkPdfProcessor implements PdfProcessor {

    @Override
    public String getOperation() {
        return "WATERMARK";
    }

    @Override
    public ProcessingResult process(ProcessingContext ctx, Map<String, Object> parameters)
            throws ProcessingException {
        long start = System.currentTimeMillis();
        String text = (String) parameters.getOrDefault("text", "CONFIDENTIAL");
        float opacity = parameters.containsKey("opacity")
            ? ((Number) parameters.get("opacity")).floatValue() : 0.3f;
        float rotation = parameters.containsKey("rotation")
            ? ((Number) parameters.get("rotation")).floatValue() : -45f;
        float fontSize = parameters.containsKey("fontSize")
            ? ((Number) parameters.get("fontSize")).floatValue() : 60f;

        Path inputPath = ctx.getInputPaths().get(0);
        Path outputPath = ctx.getOutputDirectory().resolve("watermarked.pdf");

        try (PDDocument doc = Loader.loadPDF(inputPath.toFile())) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            int totalPages = doc.getNumberOfPages();

            for (int i = 0; i < totalPages; i++) {
                if (ctx.isCancelled()) throw new ProcessingException("CANCELLED", "Job cancelled");
                PDPage page = doc.getPage(i);
                float pageWidth = page.getMediaBox().getWidth();
                float pageHeight = page.getMediaBox().getHeight();

                PDExtendedGraphicsState gs = new PDExtendedGraphicsState();
                gs.setNonStrokingAlphaConstant(opacity);
                gs.setAlphaSourceFlag(true);

                try (PDPageContentStream cs = new PDPageContentStream(
                        doc, page, PDPageContentStream.AppendMode.APPEND, true, true)) {
                    cs.setGraphicsStateParameters(gs);
                    cs.beginText();
                    cs.setFont(font, fontSize);
                    cs.setNonStrokingColor(0.5f, 0.5f, 0.5f);

                    Matrix matrix = Matrix.getRotateInstance(
                        Math.toRadians(rotation),
                        pageWidth / 2 - (text.length() * fontSize * 0.3f),
                        pageHeight / 2
                    );
                    cs.setTextMatrix(matrix);
                    cs.showText(text);
                    cs.endText();
                }
                ctx.reportProgress(10 + (int) ((double)(i + 1) / totalPages * 85));
            }

            doc.save(outputPath.toFile());
            ctx.reportProgress(100);
            return ProcessingResult.of(outputPath, System.currentTimeMillis() - start);
        } catch (IOException e) {
            throw new ProcessingException("WATERMARK_FAILED", "Failed to add watermark: " + e.getMessage(), e);
        }
    }
}
