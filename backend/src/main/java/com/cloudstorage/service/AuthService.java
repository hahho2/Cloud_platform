package com.cloudstorage.service;

import com.cloudstorage.dto.auth.*;
import com.cloudstorage.exception.BadRequestException;
import com.cloudstorage.exception.UnauthorizedException;
import com.cloudstorage.model.RefreshToken;
import com.cloudstorage.model.User;
import com.cloudstorage.repository.RefreshTokenRepository;
import com.cloudstorage.repository.UserRepository;
import com.cloudstorage.security.SecurityUtils;
import com.cloudstorage.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@SuppressWarnings("null")
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Transactional
    public LoginResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new BadRequestException("Email already registered");
        }

        User user = new User();
        user.setEmail(request.email());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName());
        user.setStorageUsedBytes(0L);
        user.setStorageLimitBytes(10L * 1024 * 1024 * 1024); // 10GB default
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(Instant.now());

        user = userRepository.save(user);
        log.info("New user registered: {}", user.getEmail());

        String accessToken = jwtUtil.createAccessToken(user.getId(), user.getEmail());
        String refreshTokenStr = jwtUtil.createRefreshToken(user.getId());

        createRefreshToken(user.getId(), refreshTokenStr);

        UserResponse userResponse = mapToUserResponse(user);
        return new LoginResponse(accessToken, refreshTokenStr, userResponse);
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
            .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }

        String accessToken = jwtUtil.createAccessToken(user.getId(), user.getEmail());
        String refreshTokenStr = jwtUtil.createRefreshToken(user.getId());

        createRefreshToken(user.getId(), refreshTokenStr);

        log.info("User logged in: {}", user.getEmail());

        UserResponse userResponse = mapToUserResponse(user);
        return new LoginResponse(accessToken, refreshTokenStr, userResponse);
    }

    @Transactional
    public TokenResponse refreshToken(RefreshTokenRequest request) {
        String token = request.refreshToken();

        if (!jwtUtil.validateToken(token)) {
            throw new UnauthorizedException("Invalid refresh token");
        }

        UUID userId = jwtUtil.extractUserId(token);

        RefreshToken refreshToken = refreshTokenRepository.findByToken(token)
            .orElseThrow(() -> new UnauthorizedException("Refresh token not found"));

        if (refreshToken.getExpiresAt().isBefore(Instant.now())) {
            refreshTokenRepository.delete(refreshToken);
            throw new UnauthorizedException("Refresh token expired");
        }

        String newAccessToken = jwtUtil.createAccessToken(userId, extractUserEmail(userId));
        String newRefreshToken = jwtUtil.createRefreshToken(userId);

        // Delete old refresh token
        refreshTokenRepository.delete(refreshToken);

        // Create new refresh token
        createRefreshToken(userId, newRefreshToken);

        return new TokenResponse(newAccessToken, newRefreshToken);
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser() {
        UUID userId = SecurityUtils.getCurrentUserId();
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new UnauthorizedException("User not found"));
        return mapToUserResponse(user);
    }

    private RefreshToken createRefreshToken(UUID userId, String token) {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUserId(userId);
        refreshToken.setToken(token);
        refreshToken.setExpiresAt(Instant.now().plus(java.time.temporal.ChronoUnit.DAYS.getDuration().multipliedBy(7)));
        refreshToken.setCreatedAt(Instant.now());
        return refreshTokenRepository.save(refreshToken);
    }

    private String extractUserEmail(UUID userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new UnauthorizedException("User not found"));
        return user.getEmail();
    }

    private UserResponse mapToUserResponse(User user) {
        return new UserResponse(
            user.getId(),
            user.getEmail(),
            user.getFullName(),
            user.getStorageUsedBytes(),
            user.getStorageLimitBytes()
        );
    }
}
