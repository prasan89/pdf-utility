package com.pdfutil.job.entity;

import com.pdfutil.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "processing_jobs")
@Getter
@Setter
@NoArgsConstructor
public class ProcessingJob extends BaseEntity {
    @Column(nullable = false, unique = true)
    private UUID correlationId;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private String operation;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private JobState state = JobState.CREATED;

    private int priority = 5;

    @Column(columnDefinition = "uuid[]")
    private UUID[] inputFileIds;

    private UUID outputFileId;

    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> parameters;

    private String errorCode;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    private int retryCount = 0;
    private int maxRetries = 3;
    private String workerId;
    private String pubsubMessageId;
    private Instant queuedAt;
    private Instant processingStartedAt;
    private Instant processingEndedAt;
    private Instant expiresAt;
}
