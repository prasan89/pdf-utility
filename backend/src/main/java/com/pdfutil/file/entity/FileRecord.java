package com.pdfutil.file.entity;

import com.pdfutil.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "files")
@Getter
@Setter
@NoArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class FileRecord extends BaseEntity {
    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private String originalName;

    @Column(nullable = false)
    private String contentType;

    @Column(nullable = false)
    private long sizeBytes;

    @Column(nullable = false)
    private String gcsBucket;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String gcsObjectKey;

    private String checksumSha256;
    private Integer pageCount;
    private boolean isEncrypted = false;
    private String scanStatus = "PENDING";

    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> metadata;

    private Instant expiresAt;
    private Instant deletedAt;
}
