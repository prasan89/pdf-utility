package com.pdfutil.file.dto;

import java.time.Instant;
import java.util.UUID;

public record FileResponse(
    UUID id,
    String originalName,
    String contentType,
    long sizeBytes,
    Integer pageCount,
    String scanStatus,
    Instant expiresAt,
    Instant createdAt
) {}
