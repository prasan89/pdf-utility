package com.pdfutil.job.dto;

import com.pdfutil.job.entity.JobState;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record JobResponse(
    UUID jobId,
    UUID correlationId,
    JobState state,
    String operation,
    Integer progress,
    UUID outputFileId,
    String downloadUrl,
    Instant downloadUrlExpiresAt,
    Long processingMs,
    String errorCode,
    String errorMessage,
    Instant createdAt,
    Instant completedAt,
    Map<String, Object> parameters
) {}
