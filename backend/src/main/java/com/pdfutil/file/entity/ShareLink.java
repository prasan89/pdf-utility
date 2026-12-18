package com.pdfutil.file.entity;

import com.pdfutil.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "share_links")
@Getter
@Setter
@NoArgsConstructor
public class ShareLink extends BaseEntity {
    @Column(nullable = false)
    private UUID fileId;

    @Column(nullable = false)
    private UUID createdBy;

    @Column(nullable = false, unique = true)
    private String token;

    private Instant expiresAt;
    private Integer maxUses;
    private int useCount = 0;
    private String passwordHash;
}
