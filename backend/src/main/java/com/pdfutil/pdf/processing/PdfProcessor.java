package com.pdfutil.pdf.processing;

import java.util.Map;

public interface PdfProcessor {
    String getOperation();
    ProcessingResult process(ProcessingContext ctx, Map<String, Object> parameters)
        throws ProcessingException;
}
