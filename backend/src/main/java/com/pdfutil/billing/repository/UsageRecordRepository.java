package com.pdfutil.billing.repository;

import com.pdfutil.billing.entity.UsageRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.UUID;

public interface UsageRecordRepository extends JpaRepository<UsageRecord, UUID> {

    @Query("SELECT COUNT(u) FROM UsageRecord u WHERE u.userId = :userId AND u.createdAt >= :since")
    long countByUserIdAndCreatedAtAfter(UUID userId, Instant since);
}
