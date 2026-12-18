package com.pdfutil.pdf.processor;

import org.springframework.stereotype.Component;

@Component
public class PdfToExcelProcessor extends LibreOfficePdfProcessor {
    @Override
    public String getOperation() { return "PDF_TO_EXCEL"; }
}
