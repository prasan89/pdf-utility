package com.pdfutil.job.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record CreateJobRequest(
    @NotBlank String operation,
    @NotNull @Size(min = 1, max = 100) List<UUID> inputFileIds,
    Map<String, Object> parameters,
    String idempotencyKey
) {}
