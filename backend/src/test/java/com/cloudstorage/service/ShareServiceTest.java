package com.cloudstorage.service;

import com.cloudstorage.dto.share.CreateShareRequest;
import com.cloudstorage.dto.share.ShareResponse;
import com.cloudstorage.exception.BadRequestException;
import com.cloudstorage.exception.ForbiddenException;
import com.cloudstorage.exception.ResourceNotFoundException;
import com.cloudstorage.model.File;
import com.cloudstorage.model.Folder;
import com.cloudstorage.model.Share;
import com.cloudstorage.model.User;
import com.cloudstorage.repository.FileRepository;
import com.cloudstorage.repository.FolderRepository;
import com.cloudstorage.repository.ShareRepository;
import com.cloudstorage.repository.UserRepository;
import com.cloudstorage.security.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("null")
class ShareServiceTest {

    @Mock
    private ShareRepository shareRepository;

    @Mock
    private FileRepository fileRepository;

    @Mock
    private FolderRepository folderRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ActivityService activityService;

    @Mock
    private HttpServletRequest httpRequest;

    @InjectMocks
    private ShareService shareService;

    private UUID userId;
    private UUID fileId;
    private UUID folderId;
    private UUID sharedWithUserId;
    private User owner;
    private User sharedWithUser;
    private File testFile;
    private Folder testFolder;
    private Share testShare;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        fileId = UUID.randomUUID();
        folderId = UUID.randomUUID();
        sharedWithUserId = UUID.randomUUID();

        owner = new User();
        owner.setId(userId);
        owner.setEmail("owner@example.com");

        sharedWithUser = new User();
        sharedWithUser.setId(sharedWithUserId);
        sharedWithUser.setEmail("shared@example.com");

        testFile = new File();
        testFile.setId(fileId);
        testFile.setName("test.pdf");
        testFile.setOwnerId(userId);

        testFolder = new Folder();
        testFolder.setId(folderId);
        testFolder.setName("TestFolder");
        testFolder.setOwnerId(userId);

        testShare = new Share();
        testShare.setId(UUID.randomUUID());
        testShare.setFileId(fileId);
        testShare.setSharedById(userId);
        testShare.setSharedWithId(sharedWithUserId);
        testShare.setPermission(Share.Permission.VIEWER);
        testShare.setCreatedAt(Instant.now());
    }

    @Test
    void createShare_FileWithReadPermission_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            CreateShareRequest request = new CreateShareRequest(fileId, null, "shared@example.com", "VIEWER");

            when(userRepository.findByEmail("shared@example.com")).thenReturn(Optional.of(sharedWithUser));
            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));
            when(shareRepository.findByFileIdAndSharedWithId(fileId, sharedWithUserId)).thenReturn(Optional.empty());
            when(shareRepository.save(any(Share.class))).thenReturn(testShare);

            // Act
            ShareResponse response = shareService.createShare(request, httpRequest);

            // Assert
            assertNotNull(response);
            assertEquals(testShare.getId(), response.id());
            assertEquals(fileId, response.fileId());
            assertEquals(Share.Permission.VIEWER, response.permission());
            verify(shareRepository).save(any(Share.class));
            verify(activityService).logActivity(eq(userId), eq("SHARE"), eq("file"), eq(fileId), anyString(), eq(httpRequest));
        }
    }

    @Test
    void createShare_FolderWithWritePermission_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            CreateShareRequest request = new CreateShareRequest(null, folderId, "shared@example.com", "EDITOR");
            testShare.setFileId(null);
            testShare.setFolderId(folderId);
            testShare.setPermission(Share.Permission.EDITOR);

            when(userRepository.findByEmail("shared@example.com")).thenReturn(Optional.of(sharedWithUser));
            when(folderRepository.findById(folderId)).thenReturn(Optional.of(testFolder));
            when(shareRepository.findByFolderIdAndSharedWithId(folderId, sharedWithUserId)).thenReturn(Optional.empty());
            when(shareRepository.save(any(Share.class))).thenReturn(testShare);

            // Act
            ShareResponse response = shareService.createShare(request, httpRequest);

            // Assert
            assertNotNull(response);
            assertEquals(folderId, response.folderId());
            assertEquals(Share.Permission.EDITOR, response.permission());
            verify(activityService).logActivity(eq(userId), eq("SHARE"), eq("folder"), eq(folderId), anyString(), eq(httpRequest));
        }
    }

    @Test
    void createShare_UserNotFound_ThrowsResourceNotFoundException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            CreateShareRequest request = new CreateShareRequest(fileId, null, "nonexistent@example.com", "read");

            when(userRepository.findByEmail("nonexistent@example.com")).thenReturn(Optional.empty());

            // Act & Assert
            assertThrows(ResourceNotFoundException.class, () -> shareService.createShare(request, httpRequest));
            verify(shareRepository, never()).save(any(Share.class));
        }
    }

    @Test
    void createShare_ShareWithSelf_ThrowsBadRequestException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            owner.setEmail("owner@example.com");
            CreateShareRequest request = new CreateShareRequest(fileId, null, "owner@example.com", "read");

            when(userRepository.findByEmail("owner@example.com")).thenReturn(Optional.of(owner));

            // Act & Assert
            assertThrows(BadRequestException.class, () -> shareService.createShare(request, httpRequest));
            verify(shareRepository, never()).save(any(Share.class));
        }
    }

    @Test
    void createShare_FileNotFound_ThrowsResourceNotFoundException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            CreateShareRequest request = new CreateShareRequest(fileId, null, "shared@example.com", "read");

            when(userRepository.findByEmail("shared@example.com")).thenReturn(Optional.of(sharedWithUser));
            when(fileRepository.findById(fileId)).thenReturn(Optional.empty());

            // Act & Assert
            assertThrows(ResourceNotFoundException.class, () -> shareService.createShare(request, httpRequest));
            verify(shareRepository, never()).save(any(Share.class));
        }
    }

    @Test
    void createShare_NotOwnerOfFile_ThrowsForbiddenException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            UUID otherUserId = UUID.randomUUID();
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(otherUserId);
            CreateShareRequest request = new CreateShareRequest(fileId, null, "shared@example.com", "read");

            when(userRepository.findByEmail("shared@example.com")).thenReturn(Optional.of(sharedWithUser));
            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));

            // Act & Assert
            assertThrows(ForbiddenException.class, () -> shareService.createShare(request, httpRequest));
            verify(shareRepository, never()).save(any(Share.class));
        }
    }

    @Test
    void createShare_FileAlreadyShared_ThrowsBadRequestException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            CreateShareRequest request = new CreateShareRequest(fileId, null, "shared@example.com", "VIEWER");

            when(userRepository.findByEmail("shared@example.com")).thenReturn(Optional.of(sharedWithUser));
            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));
            when(shareRepository.findByFileIdAndSharedWithId(fileId, sharedWithUserId)).thenReturn(Optional.of(testShare));

            // Act & Assert
            assertThrows(BadRequestException.class, () -> shareService.createShare(request, httpRequest));
            verify(shareRepository, never()).save(any(Share.class));
        }
    }

    @Test
    void createShare_FolderAlreadyShared_ThrowsBadRequestException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            CreateShareRequest request = new CreateShareRequest(null, folderId, "shared@example.com", "VIEWER");

            when(userRepository.findByEmail("shared@example.com")).thenReturn(Optional.of(sharedWithUser));
            when(folderRepository.findById(folderId)).thenReturn(Optional.of(testFolder));
            when(shareRepository.findByFolderIdAndSharedWithId(folderId, sharedWithUserId)).thenReturn(Optional.of(testShare));

            // Act & Assert
            assertThrows(BadRequestException.class, () -> shareService.createShare(request, httpRequest));
            verify(shareRepository, never()).save(any(Share.class));
        }
    }

    @Test
    void createShare_InvalidPermission_ThrowsBadRequestException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            CreateShareRequest request = new CreateShareRequest(fileId, null, "shared@example.com", "invalid");

            when(userRepository.findByEmail("shared@example.com")).thenReturn(Optional.of(sharedWithUser));
            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));
            when(shareRepository.existsByFileIdAndSharedWithId(fileId, sharedWithUserId)).thenReturn(false);

            // Act & Assert
            assertThrows(BadRequestException.class, () -> shareService.createShare(request, httpRequest));
            verify(shareRepository, never()).save(any(Share.class));
        }
    }

    @Test
    void getSharesForUser_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            Share share1 = new Share();
            share1.setId(UUID.randomUUID());
            share1.setFileId(fileId);
            share1.setSharedWithId(userId);

            Share share2 = new Share();
            share2.setId(UUID.randomUUID());
            share2.setFolderId(folderId);
            share2.setSharedWithId(userId);

            when(shareRepository.findBySharedWithId(userId)).thenReturn(Arrays.asList(share1, share2));

            // Act
            List<ShareResponse> responses = shareService.getSharesForUser();

            // Assert
            assertNotNull(responses);
            assertEquals(2, responses.size());
            verify(shareRepository).findBySharedWithId(userId);
        }
    }

    @Test
    void hasPermission_FileReadAccess_ReturnsTrue() {
        // Arrange
        testShare.setPermission(Share.Permission.VIEWER);
        when(shareRepository.findByFileIdAndSharedWithId(fileId, userId)).thenReturn(Optional.of(testShare));

        // Act
        boolean result = shareService.hasPermission(userId, fileId, "file", "read");

        // Assert
        assertTrue(result);
        verify(shareRepository).findByFileIdAndSharedWithId(fileId, userId);
    }

    @Test
    void hasPermission_FolderWriteAccessWithWritePermission_ReturnsTrue() {
        // Arrange
        testShare.setFileId(null);
        testShare.setFolderId(folderId);
        testShare.setPermission(Share.Permission.EDITOR);
        when(shareRepository.findByFolderIdAndSharedWithId(folderId, userId)).thenReturn(Optional.of(testShare));

        // Act
        boolean result = shareService.hasPermission(userId, folderId, "folder", "write");

        // Assert
        assertTrue(result);
    }

    @Test
    void hasPermission_WriteAccessWithReadPermission_ReturnsFalse() {
        // Arrange
        testShare.setPermission(Share.Permission.VIEWER);
        when(shareRepository.findByFileIdAndSharedWithId(fileId, userId)).thenReturn(Optional.of(testShare));

        // Act
        boolean result = shareService.hasPermission(userId, fileId, "file", "write");

        // Assert
        assertFalse(result);
    }

    @Test
    void hasPermission_NoShare_ReturnsFalse() {
        // Arrange
        when(shareRepository.findByFileIdAndSharedWithId(fileId, userId)).thenReturn(Optional.empty());

        // Act
        boolean result = shareService.hasPermission(userId, fileId, "file", "read");

        // Assert
        assertFalse(result);
    }

    @Test
    void hasPermission_InvalidEntityType_ReturnsFalse() {
        // Act
        boolean result = shareService.hasPermission(userId, fileId, "invalid", "read");

        // Assert
        assertFalse(result);
        verify(shareRepository, never()).findByFileIdAndSharedWithId(any(), any());
        verify(shareRepository, never()).findByFolderIdAndSharedWithId(any(), any());
    }

    @Test
    void checkPermission_DelegatesToHasPermission() {
        // Arrange
        testShare.setPermission(Share.Permission.VIEWER);
        when(shareRepository.findByFileIdAndSharedWithId(fileId, userId)).thenReturn(Optional.of(testShare));

        // Act
        boolean result = shareService.checkPermission(userId, fileId, "file", "read");

        // Assert
        assertTrue(result);
        verify(shareRepository).findByFileIdAndSharedWithId(fileId, userId);
    }
}
