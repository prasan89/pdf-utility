package com.pdfutil.auth.service;

import com.pdfutil.auth.dto.*;
import com.pdfutil.common.exception.ApiException;
import com.pdfutil.user.entity.Role;
import com.pdfutil.user.entity.User;
import com.pdfutil.user.repository.RoleRepository;
import com.pdfutil.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final StringRedisTemplate redisTemplate;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String REFRESH_KEY_PREFIX = "refresh:";
    private static final int REFRESH_TOKEN_BYTES = 64;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw ApiException.conflict("EMAIL_TAKEN", "Email address is already registered");
        }
        Role freeRole = roleRepository.findByName("FREE")
            .orElseThrow(() -> new IllegalStateException("FREE role not found"));

        User user = new User();
        user.setEmail(request.email().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setDisplayName(request.displayName());
        user.setRoles(Set.of(freeRole));
        userRepository.save(user);

        return buildAuthResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );
        User user = userRepository.findByEmail(request.email())
            .orElseThrow(() -> ApiException.notFound("User not found"));
        return buildAuthResponse(user);
    }

    public AuthResponse refresh(String refreshToken) {
        String key = REFRESH_KEY_PREFIX + refreshToken;
        String userIdStr = redisTemplate.opsForValue().get(key);
        if (userIdStr == null) {
            throw ApiException.badRequest("INVALID_REFRESH_TOKEN", "Refresh token is invalid or expired");
        }
        UUID userId = UUID.fromString(userIdStr);
        User user = userRepository.findById(userId)
            .orElseThrow(() -> ApiException.notFound("User not found"));
        redisTemplate.delete(key);
        return buildAuthResponse(user);
    }

    public void logout(String refreshToken) {
        redisTemplate.delete(REFRESH_KEY_PREFIX + refreshToken);
    }

    public void initiatePasswordReset(String email) {
        userRepository.findByEmail(email).ifPresent(user -> {
            String resetToken = generateSecureToken();
            redisTemplate.opsForValue().set("pwreset:" + resetToken, user.getId().toString(), Duration.ofHours(1));
            log.info("Password reset token generated for user {}", user.getId());
        });
    }

    @Transactional
    public void resetPassword(String token, String newPassword) {
        String userIdStr = redisTemplate.opsForValue().get("pwreset:" + token);
        if (userIdStr == null) {
            throw ApiException.badRequest("INVALID_RESET_TOKEN", "Reset token is invalid or expired");
        }
        User user = userRepository.findById(UUID.fromString(userIdStr))
            .orElseThrow(() -> ApiException.notFound("User not found"));
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        redisTemplate.delete("pwreset:" + token);
    }

    private AuthResponse buildAuthResponse(User user) {
        Set<String> roles = user.getRoles().stream().map(Role::getName).collect(Collectors.toSet());
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), roles);
        String refreshToken = generateSecureToken();

        redisTemplate.opsForValue().set(
            REFRESH_KEY_PREFIX + refreshToken,
            user.getId().toString(),
            Duration.ofSeconds(30L * 24 * 3600)
        );

        return new AuthResponse(
            accessToken, refreshToken, "Bearer",
            900L, user.getId(), user.getEmail(), user.getDisplayName(), roles
        );
    }

    private String generateSecureToken() {
        byte[] bytes = new byte[REFRESH_TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
