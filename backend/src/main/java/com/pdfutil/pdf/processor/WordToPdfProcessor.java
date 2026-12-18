package com.pdfutil.pdf.processor;

import org.springframework.stereotype.Component;

@Component
public class WordToPdfProcessor extends LibreOfficePdfProcessor {
    @Override
    public String getOperation() { return "WORD_TO_PDF"; }
}
