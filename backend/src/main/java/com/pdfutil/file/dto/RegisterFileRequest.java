package com.pdfutil.file.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record RegisterFileRequest(
    @NotBlank String objectKey,
    @NotBlank String originalName,
    @NotBlank String contentType,
    @Positive long sizeBytes,
    String checksumSha256
) {}
