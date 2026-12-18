package com.pdfutil.user.controller;

import com.pdfutil.common.exception.ApiException;
import com.pdfutil.user.entity.User;
import com.pdfutil.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> getProfile(@AuthenticationPrincipal UUID userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> ApiException.notFound("User not found"));
        return ResponseEntity.ok(toProfile(user));
    }

    @PatchMapping("/me")
    public ResponseEntity<Map<String, Object>> updateProfile(
            @AuthenticationPrincipal UUID userId,
            @RequestBody Map<String, String> updates) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> ApiException.notFound("User not found"));

        if (updates.containsKey("displayName")) user.setDisplayName(updates.get("displayName"));
        if (updates.containsKey("locale")) user.setLocale(updates.get("locale"));
        if (updates.containsKey("timezone")) user.setTimezone(updates.get("timezone"));

        userRepository.save(user);
        return ResponseEntity.ok(toProfile(user));
    }

    @DeleteMapping("/me")
    public ResponseEntity<Void> deleteAccount(@AuthenticationPrincipal UUID userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> ApiException.notFound("User not found"));
        user.setDeletedAt(Instant.now());
        user.setActive(false);
        userRepository.save(user);
        return ResponseEntity.noContent().build();
    }

    private Map<String, Object> toProfile(User user) {
        return Map.of(
            "id", user.getId().toString(),
            "email", user.getEmail(),
            "displayName", user.getDisplayName() != null ? user.getDisplayName() : "",
            "emailVerified", user.isEmailVerified(),
            "locale", user.getLocale(),
            "timezone", user.getTimezone(),
            "storageUsedBytes", user.getStorageUsedBytes(),
            "createdAt", user.getCreatedAt().toString()
        );
    }
}
