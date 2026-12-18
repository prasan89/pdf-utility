package com.pdfutil.file.controller;

import com.pdfutil.file.dto.*;
import com.pdfutil.file.service.FileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @PostMapping("/upload-url")
    public ResponseEntity<UploadUrlResponse> getUploadUrl(
            @AuthenticationPrincipal UUID userId,
            @Valid @RequestBody UploadUrlRequest request) {
        return ResponseEntity.ok(fileService.generateUploadUrl(userId, request));
    }

    @PostMapping
    public ResponseEntity<FileResponse> registerFile(
            @AuthenticationPrincipal UUID userId,
            @Valid @RequestBody RegisterFileRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(fileService.registerFile(userId, request));
    }

    @GetMapping
    public ResponseEntity<Page<FileResponse>> listFiles(
            @AuthenticationPrincipal UUID userId,
            Pageable pageable) {
        return ResponseEntity.ok(fileService.listFiles(userId, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<FileResponse> getFile(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID id) {
        return ResponseEntity.ok(fileService.getFile(userId, id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFile(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID id) {
        fileService.deleteFile(userId, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/download-url")
    public ResponseEntity<Map<String, String>> getDownloadUrl(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID id) {
        return ResponseEntity.ok(fileService.generateDownloadUrl(userId, id));
    }

    @GetMapping("/shared/{token}")
    public ResponseEntity<Map<String, String>> resolveShareLink(@PathVariable String token) {
        return ResponseEntity.ok(fileService.resolveShareLink(token));
    }
}
