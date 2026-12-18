package com.pdfutil.job.controller;

import com.pdfutil.job.dto.CreateJobRequest;
import com.pdfutil.job.dto.JobResponse;
import com.pdfutil.job.service.JobService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class JobController {

    private final JobService jobService;

    @PostMapping("/jobs")
    public ResponseEntity<JobResponse> createJob(
            @AuthenticationPrincipal UUID userId,
            @Valid @RequestBody CreateJobRequest request,
            @RequestHeader(value = "X-Idempotency-Key", required = false) String idempotencyKey) {
        String effectiveKey = idempotencyKey != null ? idempotencyKey :
            (request.idempotencyKey() != null ? request.idempotencyKey() : UUID.randomUUID().toString());
        return ResponseEntity.status(HttpStatus.CREATED).body(jobService.createJob(userId, request, effectiveKey));
    }

    @GetMapping("/jobs")
    public ResponseEntity<Page<JobResponse>> listJobs(
            @AuthenticationPrincipal UUID userId,
            Pageable pageable) {
        return ResponseEntity.ok(jobService.listJobs(userId, pageable));
    }

    @GetMapping("/jobs/{id}")
    public ResponseEntity<JobResponse> getJob(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID id) {
        return ResponseEntity.ok(jobService.getJob(userId, id));
    }

    @DeleteMapping("/jobs/{id}")
    public ResponseEntity<Void> cancelJob(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID id) {
        jobService.cancelJob(userId, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping(value = "/sse/jobs/{jobId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribeToJob(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID jobId) {
        return jobService.createSseEmitter(userId, jobId);
    }

    @GetMapping("/jobs/{id}/result-url")
    public ResponseEntity<Map<String, String>> getResultUrl(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID id) {
        return ResponseEntity.ok(jobService.getResultDownloadUrl(userId, id));
    }
}
