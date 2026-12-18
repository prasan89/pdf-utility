package com.pdfutil.file.repository;

import com.pdfutil.file.entity.FileRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FileRepository extends JpaRepository<FileRecord, UUID> {
    Page<FileRecord> findByUserId(UUID userId, Pageable pageable);
    Optional<FileRecord> findByIdAndUserId(UUID id, UUID userId);
    List<FileRecord> findByExpiresAtBeforeAndDeletedAtIsNull(Instant now);

    @Query("SELECT SUM(f.sizeBytes) FROM FileRecord f WHERE f.userId = :userId AND f.deletedAt IS NULL")
    Long sumSizeByUserId(@Param("userId") UUID userId);
}
