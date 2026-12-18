package com.pdfutil.billing.entity;

import com.pdfutil.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "usage_records")
@Getter
@Setter
@NoArgsConstructor
public class UsageRecord extends BaseEntity {
    @Column(nullable = false)
    private UUID userId;

    private UUID subscriptionId;

    @Column(nullable = false)
    private String operation;

    private Long inputSizeBytes;
    private Long outputSizeBytes;
    private Integer processingMs;
}
