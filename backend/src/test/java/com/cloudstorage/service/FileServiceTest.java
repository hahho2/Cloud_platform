package com.cloudstorage.service;

import com.cloudstorage.dto.file.*;
import com.cloudstorage.exception.BadRequestException;
import com.cloudstorage.exception.ForbiddenException;
import com.cloudstorage.exception.ResourceNotFoundException;
import com.cloudstorage.model.File;
import com.cloudstorage.model.Folder;
import com.cloudstorage.model.User;
import com.cloudstorage.repository.FileRepository;
import com.cloudstorage.repository.FolderRepository;
import com.cloudstorage.repository.UserRepository;
import com.cloudstorage.security.SecurityUtils;
import com.cloudstorage.util.S3Util;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.MalformedURLException;
import java.net.URISyntaxException;
import java.net.URL;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("null")
class FileServiceTest {

    @Mock
    private FileRepository fileRepository;

    @Mock
    private FolderRepository folderRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private S3Util s3Util;

    @Mock
    private ActivityService activityService;

    @Mock
    private ShareService shareService;

    @Mock
    private HttpServletRequest httpRequest;

    @InjectMocks
    private FileService fileService;

    private UUID userId;
    private UUID fileId;
    private UUID folderId;
    private User testUser;
    private File testFile;
    private Folder testFolder;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        fileId = UUID.randomUUID();
        folderId = UUID.randomUUID();

        testUser = new User();
        testUser.setId(userId);
        testUser.setEmail("test@example.com");
        testUser.setStorageUsedBytes(1024L);
        testUser.setStorageLimitBytes(10L * 1024 * 1024 * 1024);

        testFile = new File();
        testFile.setId(fileId);
        testFile.setName("test.pdf");
        testFile.setSizeBytes(1024L);
        testFile.setMimeType("application/pdf");
        testFile.setFolderId(folderId);
        testFile.setOwnerId(userId);
        testFile.setUploadStatus(File.UploadStatus.COMPLETED);
        testFile.setS3Key("users/" + userId + "/files/" + fileId + "/test.pdf");
        testFile.setCreatedAt(Instant.now());
        testFile.setUpdatedAt(Instant.now());

        testFolder = new Folder();
        testFolder.setId(folderId);
        testFolder.setName("TestFolder");
        testFolder.setOwnerId(userId);
    }

    @Test
    void initUpload_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            InitUploadRequest request = new InitUploadRequest("test.pdf", 1024L, "application/pdf", folderId);
            
            try {
                URL uploadUrl = new java.net.URI("https://s3.amazonaws.com/presigned-url").toURL();
                when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
                when(folderRepository.findById(folderId)).thenReturn(Optional.of(testFolder));
                when(fileRepository.save(any(File.class))).thenReturn(testFile);
                when(s3Util.generatePresignedUploadUrl(anyString())).thenReturn(uploadUrl);

                // Act
                InitUploadResponse response = fileService.initUpload(request, httpRequest);

                // Assert
                assertNotNull(response);
                assertEquals(testFile.getId(), response.fileId());
                assertNotNull(response.uploadUrl());
                assertEquals("test.pdf", testFile.getName());
                assertNotNull(response.s3Key());

                verify(userRepository).findById(userId);
                verify(folderRepository).findById(folderId);
                verify(fileRepository).save(any(File.class));
                verify(s3Util).generatePresignedUploadUrl(anyString());
                verify(activityService).logActivity(eq(userId), eq("INIT_UPLOAD"), eq("file"), any(UUID.class), anyString(), eq(httpRequest));
            } catch (MalformedURLException | URISyntaxException e) {
                fail("Exception should not be thrown: " + e.getMessage());
            }
        }
    }

    @Test
    void initUpload_StorageQuotaExceeded_ThrowsBadRequestException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            testUser.setStorageUsedBytes(testUser.getStorageLimitBytes() - 100);
            InitUploadRequest request = new InitUploadRequest("test.pdf", 1024L, "application/pdf", null);

            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

            // Act & Assert
            assertThrows(BadRequestException.class, () -> fileService.initUpload(request, httpRequest));
            verify(fileRepository, never()).save(any(File.class));
        }
    }

    @Test
    void initUpload_FolderNotFound_ThrowsResourceNotFoundException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            InitUploadRequest request = new InitUploadRequest("test.pdf", 1024L, "application/pdf", folderId);

            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(folderRepository.findById(folderId)).thenReturn(Optional.empty());

            // Act & Assert
            assertThrows(ResourceNotFoundException.class, () -> fileService.initUpload(request, httpRequest));
            verify(fileRepository, never()).save(any(File.class));
        }
    }

    @Test
    void initUpload_NoWriteAccessToFolder_ThrowsForbiddenException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            UUID otherUserId = UUID.randomUUID();
            testFolder.setOwnerId(otherUserId);
            InitUploadRequest request = new InitUploadRequest("test.pdf", 1024L, "application/pdf", folderId);

            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(folderRepository.findById(folderId)).thenReturn(Optional.of(testFolder));
            when(shareService.hasPermission(userId, folderId, "folder", "write")).thenReturn(false);

            // Act & Assert
            assertThrows(ForbiddenException.class, () -> fileService.initUpload(request, httpRequest));
            verify(fileRepository, never()).save(any(File.class));
        }
    }

    @Test
    void completeUpload_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            testFile.setUploadStatus(File.UploadStatus.INITIATED);
            CompleteUploadRequest request = new CompleteUploadRequest(fileId);

            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));
            when(fileRepository.save(any(File.class))).thenReturn(testFile);
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

            // Act
            FileResponse response = fileService.completeUpload(request, httpRequest);

            // Assert
            assertNotNull(response);
            assertEquals(fileId, response.id());
            verify(fileRepository).save(argThat(file -> "COMPLETED".equals(file.getUploadStatus())));
            verify(userRepository).save(argThat(user -> 
                user.getStorageUsedBytes() > testUser.getStorageUsedBytes()));
            verify(activityService).logActivity(eq(userId), eq("COMPLETE_UPLOAD"), eq("file"), eq(fileId), anyString(), eq(httpRequest));
        }
    }

    @Test
    void completeUpload_FileNotFound_ThrowsResourceNotFoundException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            CompleteUploadRequest request = new CompleteUploadRequest(fileId);

            when(fileRepository.findById(fileId)).thenReturn(Optional.empty());

            // Act & Assert
            assertThrows(ResourceNotFoundException.class, () -> fileService.completeUpload(request, httpRequest));
        }
    }

    @Test
    void completeUpload_NotOwner_ThrowsForbiddenException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            UUID otherUserId = UUID.randomUUID();
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(otherUserId);
            testFile.setUploadStatus(File.UploadStatus.INITIATED);
            CompleteUploadRequest request = new CompleteUploadRequest(fileId);

            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));

            // Act & Assert
            assertThrows(ForbiddenException.class, () -> fileService.completeUpload(request, httpRequest));
        }
    }

    @Test
    void completeUpload_AlreadyCompleted_ThrowsBadRequestException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            testFile.setUploadStatus(File.UploadStatus.COMPLETED);
            CompleteUploadRequest request = new CompleteUploadRequest(fileId);

            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));

            // Act & Assert
            assertThrows(BadRequestException.class, () -> fileService.completeUpload(request, httpRequest));
        }
    }

    @Test
    void completeUpload_FileNotInS3_ThrowsBadRequestException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            testFile.setUploadStatus(File.UploadStatus.INITIATED);
            CompleteUploadRequest request = new CompleteUploadRequest(fileId);

            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));

            // Act & Assert
            assertThrows(BadRequestException.class, () -> fileService.completeUpload(request, httpRequest));
        }
    }

    @Test
    void getFile_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));

            // Act
            FileResponse response = fileService.getFile(fileId, httpRequest);

            // Assert
            assertNotNull(response);
            assertEquals(fileId, response.id());
            assertEquals("test.pdf", response.name());
            verify(fileRepository).findById(fileId);
        }
    }

    @Test
    void getFile_NotOwnerButHasReadPermission_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            UUID otherUserId = UUID.randomUUID();
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(otherUserId);
            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));
            when(shareService.hasPermission(otherUserId, fileId, "file", "read")).thenReturn(true);

            // Act
            FileResponse response = fileService.getFile(fileId, httpRequest);

            // Assert
            assertNotNull(response);
            assertEquals(fileId, response.id());
            verify(shareService).hasPermission(otherUserId, fileId, "file", "read");
        }
    }

    @Test
    void getFile_NoAccess_ThrowsForbiddenException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            UUID otherUserId = UUID.randomUUID();
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(otherUserId);
            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));
            when(shareService.hasPermission(otherUserId, fileId, "file", "read")).thenReturn(false);

            // Act & Assert
            assertThrows(ForbiddenException.class, () -> fileService.getFile(fileId, httpRequest));
        }
    }

    @Test
    void downloadFile_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            String downloadUrl = "https://s3.amazonaws.com/download-url";

            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));
            try {
                URL url = new java.net.URI(downloadUrl).toURL();
                when(s3Util.generatePresignedDownloadUrl(testFile.getS3Key())).thenReturn(url);
            } catch (Exception e) {
                // ignore
            }

            // Act
            String result = fileService.downloadFile(fileId, httpRequest);

            // Assert
            assertNotNull(result);
            verify(s3Util).generatePresignedDownloadUrl(testFile.getS3Key());
            verify(activityService).logActivity(eq(userId), eq("DOWNLOAD"), eq("file"), eq(fileId), anyString(), eq(httpRequest));
        }
    }

    @Test
    void downloadFile_UploadNotCompleted_ThrowsBadRequestException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            testFile.setUploadStatus(File.UploadStatus.INITIATED);

            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));

            // Act & Assert
            assertThrows(BadRequestException.class, () -> fileService.downloadFile(fileId, httpRequest));
        }
    }

    @Test
    void deleteFile_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));
            when(fileRepository.save(any(File.class))).thenReturn(testFile);

            // Act
            fileService.deleteFile(fileId, httpRequest);

            // Assert
            verify(fileRepository).save(argThat(file -> file.getDeletedAt() != null));
            verify(activityService).logActivity(eq(userId), eq("DELETE"), eq("file"), eq(fileId), anyString(), eq(httpRequest));
        }
    }

    @Test
    void deleteFile_NotOwner_ThrowsForbiddenException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            UUID otherUserId = UUID.randomUUID();
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(otherUserId);
            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));

            // Act & Assert
            assertThrows(ForbiddenException.class, () -> fileService.deleteFile(fileId, httpRequest));
            verify(fileRepository, never()).save(any(File.class));
        }
    }
}
