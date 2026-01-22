package com.cloudstorage.service;

import com.cloudstorage.dto.auth.*;
import com.cloudstorage.exception.BadRequestException;
import com.cloudstorage.exception.UnauthorizedException;
import com.cloudstorage.model.RefreshToken;
import com.cloudstorage.model.User;
import com.cloudstorage.repository.RefreshTokenRepository;
import com.cloudstorage.repository.UserRepository;
import com.cloudstorage.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("null")
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private AuthService authService;

    private User testUser;
    private UUID testUserId;

    @BeforeEach
    void setUp() {
        testUserId = UUID.randomUUID();
        testUser = new User();
        testUser.setId(testUserId);
        testUser.setEmail("test@example.com");
        testUser.setFullName("Test User");
        testUser.setPasswordHash("hashedPassword");
        testUser.setStorageUsedBytes(0L);
        testUser.setStorageLimitBytes(10L * 1024 * 1024 * 1024);
        testUser.setCreatedAt(Instant.now());
        testUser.setUpdatedAt(Instant.now());
    }

    @Test
    void register_Success() {
        // Arrange
        RegisterRequest request = new RegisterRequest("test@example.com", "password123", "Test User");
        String encodedPassword = "encodedPassword";
        String accessToken = "accessToken";
        String refreshToken = "refreshToken";

        when(userRepository.existsByEmail(request.email())).thenReturn(false);
        when(passwordEncoder.encode(request.password())).thenReturn(encodedPassword);
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        when(jwtUtil.createAccessToken(any(UUID.class), anyString())).thenReturn(accessToken);
        when(jwtUtil.createRefreshToken(any(UUID.class))).thenReturn(refreshToken);
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenReturn(new RefreshToken());

        // Act
        LoginResponse response = authService.register(request);

        // Assert
        assertNotNull(response);
        assertEquals(accessToken, response.accessToken());
        assertEquals(refreshToken, response.refreshToken());
        assertNotNull(response.user());
        assertEquals(testUser.getId(), response.user().id());
        assertEquals(testUser.getEmail(), response.user().email());

        verify(userRepository).existsByEmail(request.email());
        verify(passwordEncoder).encode(request.password());
        verify(userRepository).save(any(User.class));
        verify(jwtUtil).createAccessToken(any(UUID.class), anyString());
        verify(jwtUtil).createRefreshToken(any(UUID.class));
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void register_EmailAlreadyExists_ThrowsBadRequestException() {
        // Arrange
        RegisterRequest request = new RegisterRequest("test@example.com", "password123", "Test User");
        when(userRepository.existsByEmail(request.email())).thenReturn(true);

        // Act & Assert
        assertThrows(BadRequestException.class, () -> authService.register(request));
        verify(userRepository).existsByEmail(request.email());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void register_CreatesUserWithDefaultStorageLimit() {
        // Arrange
        RegisterRequest request = new RegisterRequest("test@example.com", "password123", "Test User");
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);

        when(userRepository.existsByEmail(request.email())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        when(jwtUtil.createAccessToken(any(UUID.class), anyString())).thenReturn("token");
        when(jwtUtil.createRefreshToken(any(UUID.class))).thenReturn("refreshToken");
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenReturn(new RefreshToken());

        // Act
        authService.register(request);

        // Assert
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertEquals(10L * 1024 * 1024 * 1024, savedUser.getStorageLimitBytes());
        assertEquals(0L, savedUser.getStorageUsedBytes());
    }

    @Test
    void login_Success() {
        // Arrange
        LoginRequest request = new LoginRequest("test@example.com", "password123");
        String accessToken = "accessToken";
        String refreshToken = "refreshToken";

        when(userRepository.findByEmail(request.email())).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches(request.password(), testUser.getPasswordHash())).thenReturn(true);
        when(jwtUtil.createAccessToken(testUser.getId(), testUser.getEmail())).thenReturn(accessToken);
        when(jwtUtil.createRefreshToken(testUser.getId())).thenReturn(refreshToken);
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenReturn(new RefreshToken());

        // Act
        LoginResponse response = authService.login(request);

        // Assert
        assertNotNull(response);
        assertEquals(accessToken, response.accessToken());
        assertEquals(refreshToken, response.refreshToken());
        assertEquals(testUser.getId(), response.user().id());

        verify(userRepository).findByEmail(request.email());
        verify(passwordEncoder).matches(request.password(), testUser.getPasswordHash());
        verify(jwtUtil).createAccessToken(testUser.getId(), testUser.getEmail());
        verify(jwtUtil).createRefreshToken(testUser.getId());
    }

    @Test
    void login_UserNotFound_ThrowsUnauthorizedException() {
        // Arrange
        LoginRequest request = new LoginRequest("nonexistent@example.com", "password123");
        when(userRepository.findByEmail(request.email())).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(UnauthorizedException.class, () -> authService.login(request));
        verify(userRepository).findByEmail(request.email());
        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }

    @Test
    void login_InvalidPassword_ThrowsUnauthorizedException() {
        // Arrange
        LoginRequest request = new LoginRequest("test@example.com", "wrongPassword");
        when(userRepository.findByEmail(request.email())).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches(request.password(), testUser.getPasswordHash())).thenReturn(false);

        // Act & Assert
        assertThrows(UnauthorizedException.class, () -> authService.login(request));
        verify(userRepository).findByEmail(request.email());
        verify(passwordEncoder).matches(request.password(), testUser.getPasswordHash());
        verify(jwtUtil, never()).createAccessToken(any(), any());
    }

    @Test
    void refreshToken_Success() {
        // Arrange
        String oldRefreshToken = "oldRefreshToken";
        String newAccessToken = "newAccessToken";
        String newRefreshToken = "newRefreshToken";
        RefreshTokenRequest request = new RefreshTokenRequest(oldRefreshToken);

        RefreshToken refreshTokenEntity = new RefreshToken();
        refreshTokenEntity.setToken(oldRefreshToken);
        refreshTokenEntity.setUserId(testUserId);
        refreshTokenEntity.setExpiresAt(Instant.now().plusSeconds(3600));

        when(jwtUtil.validateToken(oldRefreshToken)).thenReturn(true);
        when(jwtUtil.extractUserId(oldRefreshToken)).thenReturn(testUserId);
        when(refreshTokenRepository.findByToken(oldRefreshToken)).thenReturn(Optional.of(refreshTokenEntity));
        when(jwtUtil.createAccessToken(testUserId, testUser.getEmail())).thenReturn(newAccessToken);
        when(jwtUtil.createRefreshToken(testUserId)).thenReturn(newRefreshToken);
        when(userRepository.findById(testUserId)).thenReturn(Optional.of(testUser));
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenReturn(new RefreshToken());

        // Act
        TokenResponse response = authService.refreshToken(request);

        // Assert
        assertNotNull(response);
        assertEquals(newAccessToken, response.accessToken());
        assertEquals(newRefreshToken, response.refreshToken());

        verify(jwtUtil).validateToken(oldRefreshToken);
        verify(refreshTokenRepository).delete(refreshTokenEntity);
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void refreshToken_InvalidToken_ThrowsUnauthorizedException() {
        // Arrange
        String invalidToken = "invalidToken";
        RefreshTokenRequest request = new RefreshTokenRequest(invalidToken);
        when(jwtUtil.validateToken(invalidToken)).thenReturn(false);

        // Act & Assert
        assertThrows(UnauthorizedException.class, () -> authService.refreshToken(request));
        verify(jwtUtil).validateToken(invalidToken);
        verify(refreshTokenRepository, never()).findByToken(anyString());
    }

    @Test
    void refreshToken_TokenNotFound_ThrowsUnauthorizedException() {
        // Arrange
        String token = "validButNotFoundToken";
        RefreshTokenRequest request = new RefreshTokenRequest(token);

        when(jwtUtil.validateToken(token)).thenReturn(true);
        when(jwtUtil.extractUserId(token)).thenReturn(testUserId);
        when(refreshTokenRepository.findByToken(token)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(UnauthorizedException.class, () -> authService.refreshToken(request));
        verify(refreshTokenRepository).findByToken(token);
    }

    @Test
    void refreshToken_ExpiredToken_ThrowsUnauthorizedException() {
        // Arrange
        String token = "expiredToken";
        RefreshTokenRequest request = new RefreshTokenRequest(token);

        RefreshToken refreshTokenEntity = new RefreshToken();
        refreshTokenEntity.setToken(token);
        refreshTokenEntity.setUserId(testUserId);
        refreshTokenEntity.setExpiresAt(Instant.now().minusSeconds(3600));

        when(jwtUtil.validateToken(token)).thenReturn(true);
        when(jwtUtil.extractUserId(token)).thenReturn(testUserId);
        when(refreshTokenRepository.findByToken(token)).thenReturn(Optional.of(refreshTokenEntity));

        // Act & Assert
        assertThrows(UnauthorizedException.class, () -> authService.refreshToken(request));
        verify(refreshTokenRepository).delete(refreshTokenEntity);
        verify(jwtUtil, never()).createAccessToken(any(), any());
    }
}
