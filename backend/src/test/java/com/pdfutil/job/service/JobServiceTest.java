package com.pdfutil.job.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.pdfutil.billing.service.PlanLimitService;
import com.pdfutil.common.config.AppConfig;
import com.pdfutil.common.exception.ApiException;
import com.pdfutil.file.entity.FileRecord;
import com.pdfutil.file.repository.FileRepository;
import com.pdfutil.gcs.service.GcsService;
import com.pdfutil.job.dto.CreateJobRequest;
import com.pdfutil.job.dto.JobResponse;
import com.pdfutil.job.entity.JobState;
import com.pdfutil.job.entity.ProcessingJob;
import com.pdfutil.job.repository.JobEventRepository;
import com.pdfutil.job.repository.ProcessingJobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock private ProcessingJobRepository jobRepository;
    @Mock private JobEventRepository jobEventRepository;
    @Mock private FileRepository fileRepository;
    @Mock private GcsService gcsService;
    @Mock private PlanLimitService planLimitService;
    @Mock private StringRedisTemplate redisTemplate;
    @Mock private ValueOperations<String, String> valueOps;

    private JobService jobService;

    @BeforeEach
    void setUp() {
        AppConfig appConfig = new AppConfig();
        AppConfig.GcsConfig gcsConfig = new AppConfig.GcsConfig();
        AppConfig.GcsConfig.BucketConfig buckets = new AppConfig.GcsConfig.BucketConfig();
        buckets.setResults("test-results-bucket");
        gcsConfig.setBuckets(buckets);
        gcsConfig.setSignedUrlExpiryDownload(3600L);
        appConfig.setGcs(gcsConfig);

        AppConfig.PubSubConfig pubsubConfig = new AppConfig.PubSubConfig();
        pubsubConfig.setPdfJobsTopic("pdf-jobs");
        appConfig.setPubsub(pubsubConfig);

        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOps);
        lenient().when(valueOps.get(anyString())).thenReturn(null);

        jobService = new JobService(jobRepository, jobEventRepository, fileRepository,
            gcsService, planLimitService, appConfig, redisTemplate, objectMapper);
    }

    @Test
    void createJob_firstTime_savesJobAndPublishes() {
        UUID userId = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();
        String idempotencyKey = UUID.randomUUID().toString();

        FileRecord file = new FileRecord();
        file.setUserId(userId);

        // Save returns an entity with a real ID set
        when(fileRepository.findByIdAndUserId(fileId, userId)).thenReturn(Optional.of(file));
        when(jobRepository.save(any())).thenAnswer(invocation -> {
            ProcessingJob job = invocation.getArgument(0);
            if (job.getId() == null) job.setId(UUID.randomUUID());
            return job;
        });

        CreateJobRequest request = new CreateJobRequest("MERGE", List.of(fileId), Map.of(), null);
        JobResponse response = jobService.createJob(userId, request, idempotencyKey);

        assertThat(response).isNotNull();
        assertThat(response.state()).isEqualTo(JobState.QUEUED);
        verify(jobRepository, atLeastOnce()).save(any(ProcessingJob.class));
        verify(jobEventRepository).save(any());
    }

    @Test
    void createJob_withIdempotencyKey_returnsSameJobOnDuplicate() {
        UUID userId = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();
        String idempotencyKey = "my-key-123";
        UUID existingJobId = UUID.randomUUID();

        when(valueOps.get("idempotency:" + userId + ":" + idempotencyKey))
            .thenReturn(existingJobId.toString());

        ProcessingJob existing = new ProcessingJob();
        existing.setId(existingJobId);
        existing.setUserId(userId);
        existing.setOperation("MERGE");
        existing.setState(JobState.QUEUED);
        existing.setInputFileIds(new UUID[]{fileId});
        existing.setParameters(Map.of());
        existing.setCorrelationId(UUID.randomUUID());
        existing.setRetryCount(0);
        existing.setMaxRetries(3);

        when(jobRepository.findById(existingJobId)).thenReturn(Optional.of(existing));

        CreateJobRequest request = new CreateJobRequest("MERGE", List.of(fileId), Map.of(), null);
        JobResponse response = jobService.createJob(userId, request, idempotencyKey);

        assertThat(response.jobId()).isEqualTo(existingJobId);
        verify(jobRepository, never()).save(any());
    }

    @Test
    void cancelJob_whenProcessing_setsRedisCancelFlag() {
        UUID userId = UUID.randomUUID();
        UUID jobId = UUID.randomUUID();

        ProcessingJob job = new ProcessingJob();
        job.setId(jobId);
        job.setUserId(userId);
        job.setState(JobState.PROCESSING);
        job.setInputFileIds(new UUID[]{});
        job.setParameters(Map.of());

        when(jobRepository.findByIdAndUserId(jobId, userId)).thenReturn(Optional.of(job));

        jobService.cancelJob(userId, jobId);

        // cancelJob uses set(key, value, Duration) not set(key, value, long, TimeUnit)
        verify(valueOps).set(eq("cancel:" + jobId), eq("1"), any(Duration.class));
        verify(jobRepository).save(argThat(j -> j.getState() == JobState.CANCELLED));
    }

    @Test
    void cancelJob_whenAlreadyCompleted_throwsApiException() {
        UUID userId = UUID.randomUUID();
        UUID jobId = UUID.randomUUID();

        ProcessingJob job = new ProcessingJob();
        job.setUserId(userId);
        job.setState(JobState.COMPLETED);
        job.setInputFileIds(new UUID[]{});
        job.setParameters(Map.of());

        when(jobRepository.findByIdAndUserId(jobId, userId)).thenReturn(Optional.of(job));

        assertThatThrownBy(() -> jobService.cancelJob(userId, jobId))
            .isInstanceOf(ApiException.class);
    }

    @Test
    void getJob_notFound_throwsApiException() {
        UUID userId = UUID.randomUUID();
        UUID jobId = UUID.randomUUID();

        when(jobRepository.findByIdAndUserId(jobId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> jobService.getJob(userId, jobId))
            .isInstanceOf(ApiException.class);
    }
}
