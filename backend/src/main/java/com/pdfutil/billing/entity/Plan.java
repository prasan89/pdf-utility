package com.pdfutil.billing.entity;

import com.pdfutil.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "plans")
@Getter
@Setter
@NoArgsConstructor
public class Plan extends BaseEntity {
    @Column(nullable = false, unique = true)
    private String name;

    @Column(nullable = false)
    private String displayName;

    private Integer priceMonthly;
    private Integer priceYearly;

    @Column(nullable = false)
    private long maxFileSizeBytes;

    @Column(nullable = false)
    private int maxFilesPerJob;

    @Column(nullable = false)
    private int maxJobsPerDay;

    @Column(nullable = false)
    private long maxStorageBytes;

    private boolean ocrEnabled = false;
    private boolean apiAccess = false;
    private int priority = 5;
    private boolean isActive = true;
}
