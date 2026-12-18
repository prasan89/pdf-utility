package com.pdfutil.worker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pdfutil.common.config.AppConfig;
import com.pdfutil.file.entity.FileRecord;
import com.pdfutil.file.repository.FileRepository;
import com.pdfutil.gcs.service.GcsService;
import com.pdfutil.job.entity.JobEvent;
import com.pdfutil.job.entity.JobState;
import com.pdfutil.job.entity.ProcessingJob;
import com.pdfutil.job.repository.JobEventRepository;
import com.pdfutil.job.repository.ProcessingJobRepository;
import com.pdfutil.pdf.processing.PdfProcessor;
import com.pdfutil.pdf.processing.ProcessingContext;
import com.pdfutil.pdf.processing.ProcessingException;
import com.pdfutil.pdf.processing.ProcessingResult;
import com.pdfutil.pdf.processing.ProcessorRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class WorkerService {

    private final ProcessingJobRepository jobRepository;
    private final JobEventRepository jobEventRepository;
    private final FileRepository fileRepository;
    private final GcsService gcsService;
    private final ProcessorRegistry processorRegistry;
    private final AppConfig appConfig;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Async
    public void processJob(UUID jobId) {
        log.info("Starting processing for job {}", jobId);
        ProcessingJob job = jobRepository.findById(jobId)
            .orElseThrow(() -> new IllegalArgumentException("Job not found: " + jobId));

        if (job.getState() != JobState.QUEUED) {
            log.warn("Job {} is not in QUEUED state ({}), skipping", jobId, job.getState());
            return;
        }

        String lockKey = "lock:job:" + jobId;
        String workerId = getWorkerId();
        Boolean acquired = redisTemplate.opsForValue()
            .setIfAbsent(lockKey, workerId, Duration.ofSeconds(appConfig.getWorkers().getMaxProcessingTime() + 30));
        if (!Boolean.TRUE.equals(acquired)) {
            log.warn("Job {} is already being processed by another worker", jobId);
            return;
        }

        Path workDir = null;
        try {
            updateJobState(job, JobState.PROCESSING);
            job.setWorkerId(workerId);
            job.setProcessingStartedAt(Instant.now());
            jobRepository.save(job);

            workDir = Files.createTempDirectory("pdfutil_job_" + jobId);
            Path inputDir = workDir.resolve("input");
            Path outputDir = workDir.resolve("output");
            Files.createDirectories(inputDir);
            Files.createDirectories(outputDir);

            List<Path> inputPaths = downloadInputFiles(job, inputDir);

            ProcessingContext ctx = ProcessingContext.builder()
                .jobId(jobId)
                .correlationId(job.getCorrelationId())
                .userId(job.getUserId())
                .operation(job.getOperation())
                .inputPaths(inputPaths)
                .outputDirectory(outputDir)
                .maxProcessingTimeSeconds(appConfig.getWorkers().getMaxProcessingTime())
                .cancellationCheck(() -> isCancelled(jobId))
                .progressReporter(progress -> updateProgress(jobId, progress))
                .build();

            PdfProcessor processor = processorRegistry.getProcessor(job.getOperation());
            ProcessingResult result = processor.process(ctx, job.getParameters());

            updateJobState(job, JobState.VALIDATING);
            validateOutputs(result);

            List<UUID> outputFileIds = uploadResults(job, result);

            job.setState(JobState.COMPLETED);
            job.setProcessingEndedAt(Instant.now());
            if (!outputFileIds.isEmpty()) {
                job.setOutputFileId(outputFileIds.get(0));
            }
            jobRepository.save(job);
            recordJobEvent(job, "STATE_CHANGED", "VALIDATING", "COMPLETED", null);

            log.info("Job {} completed in {}ms", jobId,
                Duration.between(job.getProcessingStartedAt(), job.getProcessingEndedAt()).toMillis());

        } catch (ProcessingException e) {
            log.error("Processing failed for job {}: [{}] {}", jobId, e.getErrorCode(), e.getMessage());
            failJob(job, e.getErrorCode(), e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error processing job {}", jobId, e);
            failJob(job, "INTERNAL_ERROR", "An unexpected error occurred: " + e.getMessage());
        } finally {
            redisTemplate.delete(lockKey);
            cleanupWorkDir(workDir);
        }
    }

    private List<Path> downloadInputFiles(ProcessingJob job, Path inputDir) throws IOException {
        List<Path> paths = new ArrayList<>();
        for (UUID fileId : job.getInputFileIds()) {
            FileRecord file = fileRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("Input file not found: " + fileId));

            Path inputPath = inputDir.resolve(fileId + "_" + file.getOriginalName());
            String downloadUrl = gcsService.generateSignedDownloadUrl(
                file.getGcsBucket(), file.getGcsObjectKey(), Duration.ofMinutes(15));

            downloadFile(downloadUrl, inputPath);
            paths.add(inputPath);
        }
        return paths;
    }

    private void downloadFile(String url, Path destination) throws IOException {
        HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).GET().build();
        try {
            HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() >= 400) {
                throw new IOException("HTTP " + response.statusCode() + " downloading file");
            }
            Files.write(destination, response.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Download interrupted", e);
        }
    }

    private void validateOutputs(ProcessingResult result) throws ProcessingException {
        for (Path output : result.getOutputFiles()) {
            if (!Files.exists(output)) {
                throw new ProcessingException("MISSING_OUTPUT", "Output file not generated: " + output);
            }
            try {
                if (Files.size(output) < 10) {
                    throw new ProcessingException("EMPTY_OUTPUT", "Output file is too small (likely empty)");
                }
            } catch (IOException e) {
                throw new ProcessingException("VALIDATION_ERROR", "Cannot read output file: " + e.getMessage());
            }
        }
    }

    private List<UUID> uploadResults(ProcessingJob job, ProcessingResult result) throws IOException {
        List<UUID> fileIds = new ArrayList<>();
        String resultsBucket = appConfig.getGcs().getBuckets().getResults();

        for (Path outputFile : result.getOutputFiles()) {
            String objectKey = "results/" + job.getUserId() + "/" + job.getId() + "/"
                + outputFile.getFileName();

            String filename = outputFile.getFileName().toString();
            String contentType = detectContentType(filename);
            String uploadUrl = gcsService.generateSignedUploadUrl(
                resultsBucket, objectKey, contentType, Duration.ofMinutes(15));

            byte[] data = Files.readAllBytes(outputFile);
            uploadFile(uploadUrl, data, contentType);

            FileRecord resultFile = new FileRecord();
            resultFile.setUserId(job.getUserId());
            resultFile.setOriginalName(filename);
            resultFile.setContentType(contentType);
            resultFile.setSizeBytes(data.length);
            resultFile.setGcsBucket(resultsBucket);
            resultFile.setGcsObjectKey(objectKey);
            resultFile.setScanStatus("CLEAN");
            resultFile.setExpiresAt(Instant.now().plus(Duration.ofDays(30)));
            fileRepository.save(resultFile);
            fileIds.add(resultFile.getId());
        }
        return fileIds;
    }

    private void uploadFile(String url, byte[] data, String contentType) throws IOException {
        HttpClient client = HttpClient.newBuilder().build();
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .header("Content-Type", contentType)
            .PUT(HttpRequest.BodyPublishers.ofByteArray(data))
            .build();
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                throw new IOException("HTTP " + response.statusCode() + " uploading result");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Upload interrupted", e);
        }
    }

    private String detectContentType(String filename) {
        String lower = filename.toLowerCase();
        if (lower.endsWith(".pdf")) return "application/pdf";
        if (lower.endsWith(".docx")) return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        if (lower.endsWith(".xlsx")) return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        if (lower.endsWith(".pptx")) return "application/vnd.openxmlformats-officedocument.presentationml.presentation";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".png")) return "image/png";
        return "application/octet-stream";
    }

    private boolean isCancelled(UUID jobId) {
        return Boolean.TRUE.toString().equals(redisTemplate.opsForValue().get("cancel:" + jobId));
    }

    private void updateProgress(UUID jobId, int progress) {
        redisTemplate.opsForValue().set("progress:" + jobId, String.valueOf(progress), Duration.ofMinutes(10));
    }

    private void updateJobState(ProcessingJob job, JobState newState) {
        JobState oldState = job.getState();
        job.setState(newState);
        jobRepository.save(job);
        recordJobEvent(job, "STATE_CHANGED", oldState.name(), newState.name(), null);
    }

    private void failJob(ProcessingJob job, String errorCode, String errorMessage) {
        if (job.getRetryCount() < job.getMaxRetries()) {
            job.setRetryCount(job.getRetryCount() + 1);
            job.setState(JobState.QUEUED);
            jobRepository.save(job);
            log.info("Job {} will retry (attempt {} of {})", job.getId(), job.getRetryCount(), job.getMaxRetries());
        } else {
            job.setState(JobState.FAILED);
            job.setErrorCode(errorCode);
            job.setErrorMessage(errorMessage);
            job.setProcessingEndedAt(Instant.now());
            jobRepository.save(job);
            recordJobEvent(job, "STATE_CHANGED", "PROCESSING", "FAILED",
                Map.of("errorCode", errorCode, "errorMessage", errorMessage));
        }
    }

    private void recordJobEvent(ProcessingJob job, String eventType, String fromState, String toState,
                                Map<String, Object> payload) {
        JobEvent event = new JobEvent();
        event.setJobId(job.getId());
        event.setEventType(eventType);
        event.setFromState(fromState);
        event.setToState(toState);
        event.setPayload(payload);
        event.setWorkerId(getWorkerId());
        jobEventRepository.save(event);
    }

    private void cleanupWorkDir(Path workDir) {
        if (workDir == null) return;
        try {
            Files.walk(workDir)
                .sorted(Comparator.reverseOrder())
                .forEach(p -> {
                    try { Files.deleteIfExists(p); } catch (IOException ignored) {}
                });
        } catch (IOException e) {
            log.warn("Failed to cleanup work directory {}: {}", workDir, e.getMessage());
        }
    }

    private String getWorkerId() {
        return System.getenv().getOrDefault("K_REVISION",
            "local-worker-" + ProcessHandle.current().pid());
    }
}
