package com.cloudstorage.service;

import com.cloudstorage.dto.share.CreateLinkShareRequest;
import com.cloudstorage.dto.share.LinkShareResponse;
import com.cloudstorage.exception.BadRequestException;
import com.cloudstorage.exception.ForbiddenException;
import com.cloudstorage.exception.ResourceNotFoundException;
import com.cloudstorage.exception.UnauthorizedException;
import com.cloudstorage.model.File;
import com.cloudstorage.model.Folder;
import com.cloudstorage.model.LinkShare;
import com.cloudstorage.repository.FileRepository;
import com.cloudstorage.repository.FolderRepository;
import com.cloudstorage.repository.LinkShareRepository;
import com.cloudstorage.security.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("null")
class LinkShareServiceTest {

    @Mock
    private LinkShareRepository linkShareRepository;

    @Mock
    private FileRepository fileRepository;

    @Mock
    private FolderRepository folderRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private ActivityService activityService;

    @Mock
    private HttpServletRequest httpRequest;

    @InjectMocks
    private LinkShareService linkShareService;

    private UUID userId;
    private UUID fileId;
    private UUID folderId;
    private File testFile;
    private Folder testFolder;
    private LinkShare testLinkShare;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        fileId = UUID.randomUUID();
        folderId = UUID.randomUUID();

        testFile = new File();
        testFile.setId(fileId);
        testFile.setName("test.pdf");
        testFile.setOwnerId(userId);

        testFolder = new Folder();
        testFolder.setId(folderId);
        testFolder.setName("TestFolder");
        testFolder.setOwnerId(userId);

        testLinkShare = new LinkShare();
        testLinkShare.setId(UUID.randomUUID());
        testLinkShare.setFileId(fileId);
        testLinkShare.setCreatedById(userId);
        testLinkShare.setToken("testtoken123");
        testLinkShare.setAccessCount(0L);
        testLinkShare.setCreatedAt(Instant.now());
    }

    @Test
    void createLinkShare_FileWithoutPassword_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            Instant expiresAt = Instant.now().plusSeconds(86400);
            CreateLinkShareRequest request = new CreateLinkShareRequest(fileId, null, null, expiresAt, null);

            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));
            when(linkShareRepository.save(any(LinkShare.class))).thenReturn(testLinkShare);

            // Act
            LinkShareResponse response = linkShareService.createLinkShare(request, httpRequest);

            // Assert
            assertNotNull(response);
            assertEquals(testLinkShare.getId(), response.id());
            assertEquals(testLinkShare.getToken(), response.token());
            verify(linkShareRepository).save(any(LinkShare.class));
            verify(activityService).logActivity(eq(userId), eq("CREATE_LINK_SHARE"), eq("file"), eq(fileId), anyString(), eq(httpRequest));
        }
    }

    @Test
    void createLinkShare_FolderWithPassword_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            String password = "secret123";
            String hashedPassword = "hashedPassword";
            CreateLinkShareRequest request = new CreateLinkShareRequest(null, folderId, password, null, 10);

            testLinkShare.setFileId(null);
            testLinkShare.setFolderId(folderId);
            testLinkShare.setPasswordHash(hashedPassword);
            testLinkShare.setMaxAccessCount(10L);

            when(folderRepository.findById(folderId)).thenReturn(Optional.of(testFolder));
            when(passwordEncoder.encode(password)).thenReturn(hashedPassword);
            when(linkShareRepository.save(any(LinkShare.class))).thenReturn(testLinkShare);

            // Act
            LinkShareResponse response = linkShareService.createLinkShare(request, httpRequest);

            // Assert
            assertNotNull(response);
            assertEquals(folderId, response.folderId());
            verify(passwordEncoder).encode(password);
            verify(linkShareRepository).save(any(LinkShare.class));
        }
    }

    @Test
    void createLinkShare_FileNotFound_ThrowsResourceNotFoundException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            CreateLinkShareRequest request = new CreateLinkShareRequest(fileId, null, null, null, null);

            when(fileRepository.findById(fileId)).thenReturn(Optional.empty());

            // Act & Assert
            assertThrows(ResourceNotFoundException.class, () -> linkShareService.createLinkShare(request, httpRequest));
            verify(linkShareRepository, never()).save(any(LinkShare.class));
        }
    }

    @Test
    void createLinkShare_NotOwnerOfFile_ThrowsForbiddenException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            UUID otherUserId = UUID.randomUUID();
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(otherUserId);
            CreateLinkShareRequest request = new CreateLinkShareRequest(fileId, null, null, null, null);

            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));

            // Act & Assert
            assertThrows(ForbiddenException.class, () -> linkShareService.createLinkShare(request, httpRequest));
            verify(linkShareRepository, never()).save(any(LinkShare.class));
        }
    }

    @Test
    void createLinkShare_ExpirationInPast_ThrowsBadRequestException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            Instant pastTime = Instant.now().minusSeconds(3600);
            CreateLinkShareRequest request = new CreateLinkShareRequest(fileId, null, null, pastTime, null);

            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));

            // Act & Assert
            assertThrows(BadRequestException.class, () -> linkShareService.createLinkShare(request, httpRequest));
            verify(linkShareRepository, never()).save(any(LinkShare.class));
        }
    }

    @Test
    void createLinkShare_BlankPassword_NotEncoded() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            CreateLinkShareRequest request = new CreateLinkShareRequest(fileId, null, "   ", null, null);

            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));
            when(linkShareRepository.save(any(LinkShare.class))).thenReturn(testLinkShare);

            // Act
            linkShareService.createLinkShare(request, httpRequest);

            // Assert
            verify(passwordEncoder, never()).encode(anyString());
        }
    }

    @Test
    void accessLinkShare_ValidTokenNoPassword_Success() {
        // Arrange
        String token = "validtoken";
        testLinkShare.setToken(token);
        testLinkShare.setPasswordHash(null);
        testLinkShare.setExpiresAt(null);
        testLinkShare.setMaxAccessCount(null);
        testLinkShare.setAccessCount(5L);

        when(linkShareRepository.findByToken(token)).thenReturn(Optional.of(testLinkShare));
        when(linkShareRepository.save(any(LinkShare.class))).thenReturn(testLinkShare);

        // Act
        LinkShareResponse response = linkShareService.accessLinkShare(token, null);

        // Assert
        assertNotNull(response);
        assertEquals(token, response.token());
        verify(linkShareRepository).save(argThat(share -> share.getAccessCount() == 6));
    }

    @Test
    void accessLinkShare_TokenNotFound_ThrowsResourceNotFoundException() {
        // Arrange
        String token = "invalidtoken";
        when(linkShareRepository.findByToken(token)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () -> linkShareService.accessLinkShare(token, null));
    }

    @Test
    void accessLinkShare_ExpiredToken_ThrowsUnauthorizedException() {
        // Arrange
        String token = "expiredtoken";
        testLinkShare.setToken(token);
        testLinkShare.setExpiresAt(Instant.now().minusSeconds(3600));

        when(linkShareRepository.findByToken(token)).thenReturn(Optional.of(testLinkShare));

        // Act & Assert
        assertThrows(UnauthorizedException.class, () -> linkShareService.accessLinkShare(token, null));
    }

    @Test
    void accessLinkShare_MaxAccessReached_ThrowsUnauthorizedException() {
        // Arrange
        String token = "maxedtoken";
        testLinkShare.setToken(token);
        testLinkShare.setMaxAccessCount(10L);
        testLinkShare.setAccessCount(10L);

        when(linkShareRepository.findByToken(token)).thenReturn(Optional.of(testLinkShare));

        // Act & Assert
        assertThrows(UnauthorizedException.class, () -> linkShareService.accessLinkShare(token, null));
    }

    @Test
    void accessLinkShare_RequiresPasswordButNotProvided_ThrowsUnauthorizedException() {
        // Arrange
        String token = "protectedtoken";
        testLinkShare.setToken(token);
        testLinkShare.setPasswordHash("hashedPassword");

        when(linkShareRepository.findByToken(token)).thenReturn(Optional.of(testLinkShare));

        // Act & Assert
        assertThrows(UnauthorizedException.class, () -> linkShareService.accessLinkShare(token, null));
    }

    @Test
    void accessLinkShare_InvalidPassword_ThrowsUnauthorizedException() {
        // Arrange
        String token = "protectedtoken";
        String password = "wrongpassword";
        testLinkShare.setToken(token);
        testLinkShare.setPasswordHash("hashedPassword");

        when(linkShareRepository.findByToken(token)).thenReturn(Optional.of(testLinkShare));
        when(passwordEncoder.matches(password, "hashedPassword")).thenReturn(false);

        // Act & Assert
        assertThrows(UnauthorizedException.class, () -> linkShareService.accessLinkShare(token, password));
    }

    @Test
    void accessLinkShare_ValidPassword_Success() {
        // Arrange
        String token = "protectedtoken";
        String password = "correctpassword";
        testLinkShare.setToken(token);
        testLinkShare.setPasswordHash("hashedPassword");
        testLinkShare.setAccessCount(0L);

        when(linkShareRepository.findByToken(token)).thenReturn(Optional.of(testLinkShare));
        when(passwordEncoder.matches(password, "hashedPassword")).thenReturn(true);
        when(linkShareRepository.save(any(LinkShare.class))).thenReturn(testLinkShare);

        // Act
        LinkShareResponse response = linkShareService.accessLinkShare(token, password);

        // Assert
        assertNotNull(response);
        verify(passwordEncoder).matches(password, "hashedPassword");
        verify(linkShareRepository).save(argThat(share -> share.getAccessCount() == 1));
    }

    @Test
    void validateAccess_AllConditionsMet_NoException() {
        // Arrange
        testLinkShare.setExpiresAt(Instant.now().plusSeconds(3600));
        testLinkShare.setMaxAccessCount(10L);
        testLinkShare.setAccessCount(5L);
        testLinkShare.setPasswordHash(null);

        // Act & Assert
        assertDoesNotThrow(() -> linkShareService.validateAccess(testLinkShare, null));
    }

    @Test
    void validateAccess_NotExpiredButNoExpiration_NoException() {
        // Arrange
        testLinkShare.setExpiresAt(null);
        testLinkShare.setMaxAccessCount(null);
        testLinkShare.setPasswordHash(null);

        // Act & Assert
        assertDoesNotThrow(() -> linkShareService.validateAccess(testLinkShare, null));
    }
}
