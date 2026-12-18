package com.pdfutil.pdf.processor;

import org.springframework.stereotype.Component;

@Component
public class ExcelToPdfProcessor extends LibreOfficePdfProcessor {
    @Override
    public String getOperation() { return "EXCEL_TO_PDF"; }
}
