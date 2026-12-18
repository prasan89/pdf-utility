package com.pdfutil.pdf.processor;

import org.springframework.stereotype.Component;

@Component
public class PowerPointToPdfProcessor extends LibreOfficePdfProcessor {
    @Override
    public String getOperation() { return "POWERPOINT_TO_PDF"; }
}
