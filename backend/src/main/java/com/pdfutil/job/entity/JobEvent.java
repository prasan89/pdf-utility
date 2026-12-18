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
@Table(name = "job_events")
@Getter
@Setter
@NoArgsConstructor
public class JobEvent extends BaseEntity {
    @Column(nullable = false)
    private UUID jobId;

    @Column(nullable = false)
    private String eventType;

    private String fromState;
    private String toState;

    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> payload;

    private String workerId;
    private Instant occurredAt = Instant.now();
}
