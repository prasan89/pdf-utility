package com.pdfutil.job.repository;

import com.pdfutil.job.entity.JobEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface JobEventRepository extends JpaRepository<JobEvent, UUID> {
    List<JobEvent> findByJobIdOrderByOccurredAtAsc(UUID jobId);
}
