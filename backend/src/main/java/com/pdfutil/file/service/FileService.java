package com.pdfutil.file.service;

import com.pdfutil.billing.service.PlanLimitService;
import com.pdfutil.common.config.AppConfig;
import com.pdfutil.common.exception.ApiException;
import com.pdfutil.file.dto.*;
import com.pdfutil.file.entity.FileRecord;
import com.pdfutil.file.entity.ShareLink;
import com.pdfutil.file.repository.FileRepository;
import com.pdfutil.file.repository.ShareLinkRepository;
import com.pdfutil.gcs.service.GcsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
        "application/pdf",
        "image/jpeg", "image/jpg", "image/png", "image/gif", "image/tiff", "image/webp",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/msword",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "application/vnd.ms-excel",
        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        "application/vnd.ms-powerpoint",
        "text/html"
    );

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final FileRepository fileRepository;
    private final ShareLinkRepository shareLinkRepository;
    private final GcsService gcsService;
    private final PlanLimitService planLimitService;
    private final AppConfig appConfig;

    public UploadUrlResponse generateUploadUrl(UUID userId, UploadUrlRequest request) {
        if (!ALLOWED_CONTENT_TYPES.contains(request.contentType().toLowerCase())) {
            throw ApiException.badRequest("UNSUPPORTED_FILE_TYPE",
                "File type '" + request.contentType() + "' is not supported");
        }
        planLimitService.validateFileSizeLimit(userId, request.sizeBytes());

        String objectKey = "uploads/" + userId + "/" + UUID.randomUUID() + "/" + sanitizeFilename(request.filename());
        String bucket = appConfig.getGcs().getBuckets().getUploads();
        Duration expiry = Duration.ofSeconds(appConfig.getGcs().getSignedUrlExpiryUpload());

        String uploadUrl = gcsService.generateSignedUploadUrl(bucket, objectKey, request.contentType(), expiry);
        Instant expiresAt = Instant.now().plus(expiry);

        return new UploadUrlResponse(uploadUrl, objectKey, expiresAt);
    }

    @Transactional
    public FileResponse registerFile(UUID userId, RegisterFileRequest request) {
        planLimitService.validateFileSizeLimit(userId, request.sizeBytes());

        String bucket = appConfig.getGcs().getBuckets().getUploads();
        if (!request.objectKey().startsWith("uploads/" + userId + "/")) {
            throw ApiException.forbidden("You do not own this object key");
        }

        FileRecord file = new FileRecord();
        file.setUserId(userId);
        file.setOriginalName(request.originalName());
        file.setContentType(request.contentType());
        file.setSizeBytes(request.sizeBytes());
        file.setGcsBucket(bucket);
        file.setGcsObjectKey(request.objectKey());
        file.setChecksumSha256(request.checksumSha256());
        file.setScanStatus("PENDING");

        int planTtlDays = planLimitService.getUserPlan(userId).equals("FREE")
            ? appConfig.getStorage().getResultsTtlDays().getFree()
            : appConfig.getStorage().getResultsTtlDays().getPro();
        file.setExpiresAt(Instant.now().plus(Duration.ofDays(planTtlDays * 10L)));

        fileRepository.save(file);
        return toResponse(file);
    }

    public Page<FileResponse> listFiles(UUID userId, Pageable pageable) {
        return fileRepository.findByUserId(userId, pageable).map(this::toResponse);
    }

    public FileResponse getFile(UUID userId, UUID fileId) {
        return fileRepository.findByIdAndUserId(fileId, userId)
            .map(this::toResponse)
            .orElseThrow(() -> ApiException.notFound("File not found"));
    }

    @Transactional
    public void deleteFile(UUID userId, UUID fileId) {
        FileRecord file = fileRepository.findByIdAndUserId(fileId, userId)
            .orElseThrow(() -> ApiException.notFound("File not found"));
        file.setDeletedAt(Instant.now());
        fileRepository.save(file);
        log.info("Scheduled GCS deletion for {}/{}", file.getGcsBucket(), file.getGcsObjectKey());
    }

    public Map<String, String> generateDownloadUrl(UUID userId, UUID fileId) {
        FileRecord file = fileRepository.findByIdAndUserId(fileId, userId)
            .orElseThrow(() -> ApiException.notFound("File not found"));
        Duration expiry = Duration.ofSeconds(appConfig.getGcs().getSignedUrlExpiryDownload());
        String url = gcsService.generateSignedDownloadUrl(file.getGcsBucket(), file.getGcsObjectKey(), expiry);
        Instant expiresAt = Instant.now().plus(expiry);
        return Map.of("downloadUrl", url, "expiresAt", expiresAt.toString());
    }

    @Transactional
    public Map<String, String> resolveShareLink(String token) {
        ShareLink link = shareLinkRepository.findByToken(token)
            .orElseThrow(() -> ApiException.notFound("Share link not found or expired"));

        if (link.getExpiresAt() != null && link.getExpiresAt().isBefore(Instant.now())) {
            throw ApiException.badRequest("SHARE_LINK_EXPIRED", "This share link has expired");
        }
        if (link.getMaxUses() != null && link.getUseCount() >= link.getMaxUses()) {
            throw ApiException.badRequest("SHARE_LINK_EXHAUSTED", "This share link has reached its maximum uses");
        }

        link.setUseCount(link.getUseCount() + 1);
        shareLinkRepository.save(link);

        FileRecord file = fileRepository.findById(link.getFileId())
            .orElseThrow(() -> ApiException.notFound("File not found"));

        Duration expiry = Duration.ofSeconds(appConfig.getGcs().getSignedUrlExpiryDownload());
        String url = gcsService.generateSignedDownloadUrl(file.getGcsBucket(), file.getGcsObjectKey(), expiry);
        return Map.of("downloadUrl", url, "filename", file.getOriginalName());
    }

    private FileResponse toResponse(FileRecord f) {
        return new FileResponse(f.getId(), f.getOriginalName(), f.getContentType(),
            f.getSizeBytes(), f.getPageCount(), f.getScanStatus(), f.getExpiresAt(), f.getCreatedAt());
    }

    private String sanitizeFilename(String filename) {
        return filename.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
