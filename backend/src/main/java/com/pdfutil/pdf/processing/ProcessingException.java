package com.pdfutil.pdf.processing;

public class ProcessingException extends Exception {
    private final String errorCode;

    public ProcessingException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ProcessingException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
