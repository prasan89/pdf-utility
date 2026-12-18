package com.pdfutil.gcs.service;

import com.google.cloud.storage.*;
import com.pdfutil.common.config.AppConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class GcsServiceImpl implements GcsService {

    private final AppConfig appConfig;
    private final Storage storage;

    @Override
    public String generateSignedUploadUrl(String bucket, String objectKey, String contentType, Duration expiry) {
        if (appConfig.getGcs().isUseLocalStorage()) {
            return localUrl("upload", bucket, objectKey);
        }
        BlobInfo blobInfo = BlobInfo.newBuilder(BlobId.of(bucket, objectKey))
            .setContentType(contentType)
            .build();
        URL url = storage.signUrl(blobInfo, expiry.getSeconds(), TimeUnit.SECONDS,
            Storage.SignUrlOption.httpMethod(HttpMethod.PUT),
            Storage.SignUrlOption.withV4Signature());
        return url.toString();
    }

    @Override
    public String generateSignedDownloadUrl(String bucket, String objectKey, Duration expiry) {
        if (appConfig.getGcs().isUseLocalStorage()) {
            return localUrl("download", bucket, objectKey);
        }
        BlobInfo blobInfo = BlobInfo.newBuilder(BlobId.of(bucket, objectKey)).build();
        URL url = storage.signUrl(blobInfo, expiry.getSeconds(), TimeUnit.SECONDS,
            Storage.SignUrlOption.withV4Signature());
        return url.toString();
    }

    @Override
    public void deleteObject(String bucket, String objectKey) {
        if (appConfig.getGcs().isUseLocalStorage()) {
            try {
                Path path = localPath(bucket, objectKey);
                Files.deleteIfExists(path);
            } catch (Exception e) {
                log.warn("Failed to delete local file {}/{}: {}", bucket, objectKey, e.getMessage());
            }
            return;
        }
        storage.delete(BlobId.of(bucket, objectKey));
    }

    @Override
    public boolean objectExists(String bucket, String objectKey) {
        if (appConfig.getGcs().isUseLocalStorage()) {
            return Files.exists(localPath(bucket, objectKey));
        }
        Blob blob = storage.get(BlobId.of(bucket, objectKey));
        return blob != null && blob.exists();
    }

    private String localUrl(String operation, String bucket, String objectKey) {
        return String.format("http://localhost:8080/dev-storage/%s/%s/%s", operation, bucket, objectKey);
    }

    private Path localPath(String bucket, String objectKey) {
        return Path.of(appConfig.getGcs().getLocalStoragePath(), bucket, objectKey);
    }
}
