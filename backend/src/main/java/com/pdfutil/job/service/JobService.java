package com.pdfutil.job.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.cloud.spring.pubsub.core.PubSubTemplate;
import com.pdfutil.billing.service.PlanLimitService;
import com.pdfutil.common.config.AppConfig;
import com.pdfutil.common.exception.ApiException;
import com.pdfutil.file.repository.FileRepository;
import com.pdfutil.gcs.service.GcsService;
import com.pdfutil.job.dto.CreateJobRequest;
import com.pdfutil.job.dto.JobResponse;
import com.pdfutil.job.entity.JobEvent;
import com.pdfutil.job.entity.JobState;
import com.pdfutil.job.entity.ProcessingJob;
import com.pdfutil.job.repository.JobEventRepository;
import com.pdfutil.job.repository.ProcessingJobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class JobService {

    private final ProcessingJobRepository jobRepository;
    private final JobEventRepository jobEventRepository;
    private final FileRepository fileRepository;
    private final GcsService gcsService;
    private final PlanLimitService planLimitService;
    private final AppConfig appConfig;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    // Optional: null when spring.cloud.gcp.pubsub.enabled=false (local profile)
    @Autowired(required = false)
    private PubSubTemplate pubSubTemplate;

    private final Map<UUID, List<SseEmitter>> sseEmitters = new ConcurrentHashMap<>();

    private static final String IDEMPOTENCY_PREFIX = "idempotency:";

    @Transactional
    public JobResponse createJob(UUID userId, CreateJobRequest request, String idempotencyKey) {
        // Idempotency check
        String idempotencyRedisKey = IDEMPOTENCY_PREFIX + userId + ":" + idempotencyKey;
        String existingJobId = redisTemplate.opsForValue().get(idempotencyRedisKey);
        if (existingJobId != null) {
            return jobRepository.findById(UUID.fromString(existingJobId))
                .map(this::toResponse)
                .orElseThrow(() -> ApiException.notFound("Job not found"));
        }

        // Validate plan limits
        planLimitService.validateDailyJobLimit(userId);
        planLimitService.validateOperationAccess(userId, request.operation());

        // Validate input files belong to user
        for (UUID fileId : request.inputFileIds()) {
            fileRepository.findByIdAndUserId(fileId, userId)
                .orElseThrow(() -> ApiException.badRequest("INVALID_FILE",
                    "File " + fileId + " not found or does not belong to you"));
        }

        ProcessingJob job = new ProcessingJob();
        job.setCorrelationId(UUID.randomUUID());
        job.setUserId(userId);
        job.setOperation(request.operation());
        job.setState(JobState.QUEUED);
        job.setInputFileIds(request.inputFileIds().toArray(new UUID[0]));
        job.setParameters(request.parameters() != null ? request.parameters() : Map.of());
        job.setQueuedAt(Instant.now());
        job.setExpiresAt(Instant.now().plus(Duration.ofDays(30)));
        jobRepository.save(job);

        // Store idempotency key
        redisTemplate.opsForValue().set(idempotencyRedisKey, job.getId().toString(), Duration.ofHours(24));

        // Record job event
        recordJobEvent(job.getId(), "STATE_CHANGED", null, "QUEUED", null);

        // Publish to Pub/Sub
        publishJobMessage(job);

        return toResponse(job);
    }

    public Page<JobResponse> listJobs(UUID userId, Pageable pageable) {
        return jobRepository.findByUserId(userId, pageable).map(this::toResponse);
    }

    public JobResponse getJob(UUID userId, UUID jobId) {
        ProcessingJob job = jobRepository.findByIdAndUserId(jobId, userId)
            .orElseThrow(() -> ApiException.notFound("Job not found"));
        return toResponse(job);
    }

    @Transactional
    public void cancelJob(UUID userId, UUID jobId) {
        ProcessingJob job = jobRepository.findByIdAndUserId(jobId, userId)
            .orElseThrow(() -> ApiException.notFound("Job not found"));

        if (job.getState() == JobState.COMPLETED || job.getState() == JobState.FAILED) {
            throw ApiException.conflict("CANNOT_CANCEL", "Job is already " + job.getState());
        }
        if (job.getState() == JobState.PROCESSING) {
            // Signal cancellation via Redis
            redisTemplate.opsForValue().set("cancel:" + jobId, "1", Duration.ofMinutes(10));
        }
        job.setState(JobState.CANCELLED);
        jobRepository.save(job);
        recordJobEvent(job.getId(), "STATE_CHANGED", job.getState().name(), "CANCELLED", null);
    }

    public SseEmitter createSseEmitter(UUID userId, UUID jobId) {
        jobRepository.findByIdAndUserId(jobId, userId)
            .orElseThrow(() -> ApiException.notFound("Job not found"));

        SseEmitter emitter = new SseEmitter(300_000L);
        sseEmitters.computeIfAbsent(jobId, k -> new ArrayList<>()).add(emitter);

        emitter.onCompletion(() -> removeSseEmitter(jobId, emitter));
        emitter.onTimeout(() -> removeSseEmitter(jobId, emitter));
        emitter.onError(e -> removeSseEmitter(jobId, emitter));

        // Send current state
        try {
            ProcessingJob job = jobRepository.findById(jobId).orElse(null);
            if (job != null) {
                emitter.send(SseEmitter.event()
                    .name("job.state")
                    .data("{\"state\":\"" + job.getState() + "\"}"));
            }
        } catch (Exception e) {
            log.warn("Failed to send initial SSE state: {}", e.getMessage());
        }

        return emitter;
    }

    public Map<String, String> getResultDownloadUrl(UUID userId, UUID jobId) {
        ProcessingJob job = jobRepository.findByIdAndUserId(jobId, userId)
            .orElseThrow(() -> ApiException.notFound("Job not found"));
        if (job.getState() != JobState.COMPLETED || job.getOutputFileId() == null) {
            throw ApiException.badRequest("RESULT_NOT_READY", "Job result is not available");
        }
        return fileRepository.findById(job.getOutputFileId())
            .map(file -> {
                Duration expiry = Duration.ofSeconds(appConfig.getGcs().getSignedUrlExpiryDownload());
                String url = gcsService.generateSignedDownloadUrl(file.getGcsBucket(), file.getGcsObjectKey(), expiry);
                return Map.of("downloadUrl", url, "expiresAt", Instant.now().plus(expiry).toString());
            })
            .orElseThrow(() -> ApiException.notFound("Result file not found"));
    }

    public void publishJobCompletion(UUID jobId) {
        jobRepository.findById(jobId).ifPresent(job -> {
            List<SseEmitter> emitters = sseEmitters.get(jobId);
            if (emitters == null) return;

            String eventName = job.getState() == JobState.COMPLETED ? "job.complete" : "job.failed";
            String data;
            try {
                Map<String, Object> payload = new HashMap<>();
                payload.put("state", job.getState().name());
                if (job.getOutputFileId() != null) {
                    fileRepository.findById(job.getOutputFileId()).ifPresent(f -> {
                        Duration expiry = Duration.ofSeconds(appConfig.getGcs().getSignedUrlExpiryDownload());
                        payload.put("downloadUrl", gcsService.generateSignedDownloadUrl(
                            f.getGcsBucket(), f.getGcsObjectKey(), expiry));
                    });
                }
                if (job.getErrorCode() != null) payload.put("errorCode", job.getErrorCode());
                if (job.getErrorMessage() != null) payload.put("errorMessage", job.getErrorMessage());
                data = objectMapper.writeValueAsString(payload);
            } catch (Exception e) {
                data = "{\"state\":\"" + job.getState() + "\"}";
            }

            List<SseEmitter> deadEmitters = new ArrayList<>();
            for (SseEmitter emitter : emitters) {
                try {
                    String finalData = data;
                    emitter.send(SseEmitter.event().name(eventName).data(finalData));
                    emitter.complete();
                    deadEmitters.add(emitter);
                } catch (Exception e) {
                    deadEmitters.add(emitter);
                }
            }
            emitters.removeAll(deadEmitters);
        });
    }

    private void publishJobMessage(ProcessingJob job) {
        try {
            Map<String, Object> message = new HashMap<>();
            message.put("jobId", job.getId().toString());
            message.put("correlationId", job.getCorrelationId().toString());
            message.put("userId", job.getUserId().toString());
            message.put("operation", job.getOperation());
            message.put("inputFileIds", Arrays.stream(job.getInputFileIds()).map(UUID::toString).toArray());
            message.put("parameters", job.getParameters());
            message.put("priority", job.getPriority());
            message.put("publishedAt", Instant.now().toString());
            String json = objectMapper.writeValueAsString(message);

            if (pubSubTemplate != null) {
                String topic = appConfig.getPubsub().getPdfJobsTopic();
                pubSubTemplate.publish(topic, json);
                log.info("Job {} published to Pub/Sub topic {}", job.getId(), topic);
            } else {
                log.info("Job {} queued (Pub/Sub disabled in local mode): {}", job.getId(), json);
            }
        } catch (Exception e) {
            log.warn("Failed to publish job message: {}", e.getMessage());
        }
    }

    private void recordJobEvent(UUID jobId, String eventType, String fromState, String toState, Map<String, Object> payload) {
        JobEvent event = new JobEvent();
        event.setJobId(jobId);
        event.setEventType(eventType);
        event.setFromState(fromState);
        event.setToState(toState);
        event.setPayload(payload);
        jobEventRepository.save(event);
    }

    private void removeSseEmitter(UUID jobId, SseEmitter emitter) {
        List<SseEmitter> emitters = sseEmitters.get(jobId);
        if (emitters != null) {
            emitters.remove(emitter);
            if (emitters.isEmpty()) sseEmitters.remove(jobId);
        }
    }

    private JobResponse toResponse(ProcessingJob job) {
        Long processingMs = null;
        if (job.getProcessingStartedAt() != null && job.getProcessingEndedAt() != null) {
            processingMs = Duration.between(job.getProcessingStartedAt(), job.getProcessingEndedAt()).toMillis();
        }
        return new JobResponse(
            job.getId(),
            job.getCorrelationId(),
            job.getState(),
            job.getOperation(),
            null,
            job.getOutputFileId(),
            null,
            null,
            processingMs,
            job.getErrorCode(),
            job.getErrorMessage(),
            job.getCreatedAt(),
            job.getProcessingEndedAt(),
            job.getParameters()
        );
    }
}
