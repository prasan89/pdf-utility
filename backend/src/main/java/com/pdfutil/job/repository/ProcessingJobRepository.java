package com.pdfutil.job.repository;

import com.pdfutil.job.entity.JobState;
import com.pdfutil.job.entity.ProcessingJob;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProcessingJobRepository extends JpaRepository<ProcessingJob, UUID> {
    Page<ProcessingJob> findByUserId(UUID userId, Pageable pageable);
    Optional<ProcessingJob> findByIdAndUserId(UUID id, UUID userId);
    Optional<ProcessingJob> findByCorrelationId(UUID correlationId);
    List<ProcessingJob> findByState(JobState state);
    List<ProcessingJob> findByExpiresAtBeforeAndStateNotIn(Instant now, List<JobState> states);
    long countByUserIdAndCreatedAtAfter(UUID userId, Instant since);
}
