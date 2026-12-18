package com.pdfutil.gcs.service;

import java.time.Duration;

public interface GcsService {
    String generateSignedUploadUrl(String bucket, String objectKey, String contentType, Duration expiry);
    String generateSignedDownloadUrl(String bucket, String objectKey, Duration expiry);
    void deleteObject(String bucket, String objectKey);
    boolean objectExists(String bucket, String objectKey);
}
