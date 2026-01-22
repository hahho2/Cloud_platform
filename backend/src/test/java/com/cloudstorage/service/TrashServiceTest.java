package com.cloudstorage.service;

import com.cloudstorage.dto.file.FileResponse;
import com.cloudstorage.dto.folder.FolderResponse;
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
class TrashServiceTest {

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
    private HttpServletRequest httpRequest;

    @InjectMocks
    private TrashService trashService;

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
        testUser.setStorageUsedBytes(2048L);

        testFile = new File();
        testFile.setId(fileId);
        testFile.setName("test.pdf");
        testFile.setSizeBytes(1024L);
        testFile.setOwnerId(userId);
        testFile.setS3Key("users/" + userId + "/files/" + fileId + "/test.pdf");
        testFile.setDeletedAt(Instant.now());

        testFolder = new Folder();
        testFolder.setId(folderId);
        testFolder.setName("TestFolder");
        testFolder.setOwnerId(userId);
        testFolder.setDeletedAt(Instant.now());
    }

    @Test
    void listTrashFiles_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            File file1 = new File();
            file1.setId(UUID.randomUUID());
            file1.setName("file1.pdf");
            file1.setOwnerId(userId);
            file1.setDeletedAt(Instant.now());

            File file2 = new File();
            file2.setId(UUID.randomUUID());
            file2.setName("file2.pdf");
            file2.setOwnerId(userId);
            file2.setDeletedAt(Instant.now());

            when(fileRepository.findByOwnerIdAndDeletedAtIsNotNull(userId))
                .thenReturn(Arrays.asList(file1, file2));

            // Act
            List<FileResponse> responses = trashService.listTrashFiles();

            // Assert
            assertNotNull(responses);
            assertEquals(2, responses.size());
            verify(fileRepository).findByOwnerIdAndDeletedAtIsNotNull(userId);
        }
    }

    @Test
    void listTrashFolders_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            Folder folder1 = new Folder();
            folder1.setId(UUID.randomUUID());
            folder1.setName("folder1");
            folder1.setOwnerId(userId);
            folder1.setDeletedAt(Instant.now());

            when(folderRepository.findByOwnerIdAndDeletedAtIsNotNull(userId))
                .thenReturn(Arrays.asList(folder1, testFolder));

            // Act
            List<FolderResponse> responses = trashService.listTrashFolders();

            // Assert
            assertNotNull(responses);
            assertEquals(2, responses.size());
            verify(folderRepository).findByOwnerIdAndDeletedAtIsNotNull(userId);
        }
    }

    @Test
    void restoreFile_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));
            when(fileRepository.save(any(File.class))).thenReturn(testFile);

            // Act
            FileResponse response = trashService.restoreFile(fileId, httpRequest);

            // Assert
            assertNotNull(response);
            assertEquals(fileId, response.id());
            verify(fileRepository).save(argThat(file -> file.getDeletedAt() == null));
            verify(activityService).logActivity(eq(userId), eq("RESTORE"), eq("file"), eq(fileId), anyString(), eq(httpRequest));
        }
    }

    @Test
    void restoreFile_FileNotFound_ThrowsResourceNotFoundException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(fileRepository.findById(fileId)).thenReturn(Optional.empty());

            // Act & Assert
            assertThrows(ResourceNotFoundException.class, () -> trashService.restoreFile(fileId, httpRequest));
        }
    }

    @Test
    void restoreFile_NotOwner_ThrowsForbiddenException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            UUID otherUserId = UUID.randomUUID();
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(otherUserId);
            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));

            // Act & Assert
            assertThrows(ForbiddenException.class, () -> trashService.restoreFile(fileId, httpRequest));
            verify(fileRepository, never()).save(any(File.class));
        }
    }

    @Test
    void restoreFile_NotInTrash_ThrowsForbiddenException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            testFile.setDeletedAt(null);
            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));

            // Act & Assert
            assertThrows(ForbiddenException.class, () -> trashService.restoreFile(fileId, httpRequest));
            verify(fileRepository, never()).save(any(File.class));
        }
    }

    @Test
    void restoreFolder_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(folderRepository.findById(folderId)).thenReturn(Optional.of(testFolder));
            when(folderRepository.save(any(Folder.class))).thenReturn(testFolder);

            // Act
            FolderResponse response = trashService.restoreFolder(folderId, httpRequest);

            // Assert
            assertNotNull(response);
            assertEquals(folderId, response.id());
            verify(folderRepository).save(argThat(folder -> folder.getDeletedAt() == null));
            verify(activityService).logActivity(eq(userId), eq("RESTORE"), eq("folder"), eq(folderId), anyString(), eq(httpRequest));
        }
    }

    @Test
    void restoreFolder_NotInTrash_ThrowsForbiddenException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            testFolder.setDeletedAt(null);
            when(folderRepository.findById(folderId)).thenReturn(Optional.of(testFolder));

            // Act & Assert
            assertThrows(ForbiddenException.class, () -> trashService.restoreFolder(folderId, httpRequest));
        }
    }

    @Test
    void permanentlyDeleteFile_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

            // Act
            trashService.permanentlyDeleteFile(fileId, httpRequest);

            // Assert
            verify(s3Util).deleteObject(testFile.getS3Key());
            verify(userRepository).save(argThat(user -> 
                user.getStorageUsedBytes() == testUser.getStorageUsedBytes() - testFile.getSizeBytes()));
            verify(fileRepository).delete(testFile);
            verify(activityService).logActivity(eq(userId), eq("PERMANENT_DELETE"), eq("file"), eq(fileId), anyString(), eq(httpRequest));
        }
    }

    @Test
    void permanentlyDeleteFile_NotInTrash_ThrowsForbiddenException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            testFile.setDeletedAt(null);
            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));

            // Act & Assert
            assertThrows(ForbiddenException.class, () -> trashService.permanentlyDeleteFile(fileId, httpRequest));
            verify(fileRepository, never()).delete(any(File.class));
        }
    }

    @Test
    void permanentlyDeleteFile_NotOwner_ThrowsForbiddenException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            UUID otherUserId = UUID.randomUUID();
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(otherUserId);
            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));

            // Act & Assert
            assertThrows(ForbiddenException.class, () -> trashService.permanentlyDeleteFile(fileId, httpRequest));
            verify(fileRepository, never()).delete(any(File.class));
        }
    }

    @Test
    void permanentlyDeleteFile_FileNotFound_ThrowsResourceNotFoundException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(fileRepository.findById(fileId)).thenReturn(Optional.empty());

            // Act & Assert
            assertThrows(ResourceNotFoundException.class, () -> trashService.permanentlyDeleteFile(fileId, httpRequest));
        }
    }

    @Test
    void permanentlyDeleteFile_WithNullS3Key_SkipsS3Deletion() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            testFile.setS3Key(null);
            when(fileRepository.findById(fileId)).thenReturn(Optional.of(testFile));
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

            // Act
            trashService.permanentlyDeleteFile(fileId, httpRequest);

            // Assert
            verify(s3Util, never()).deleteObject(anyString());
            verify(fileRepository).delete(testFile);
        }
    }

    @Test
    void permanentlyDeleteFolder_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(folderRepository.findById(folderId)).thenReturn(Optional.of(testFolder));

            // Act
            trashService.permanentlyDeleteFolder(folderId, httpRequest);

            // Assert
            verify(folderRepository).delete(testFolder);
            verify(activityService).logActivity(eq(userId), eq("PERMANENT_DELETE"), eq("folder"), eq(folderId), anyString(), eq(httpRequest));
        }
    }

    @Test
    void permanentlyDeleteFolder_NotInTrash_ThrowsForbiddenException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            testFolder.setDeletedAt(null);
            when(folderRepository.findById(folderId)).thenReturn(Optional.of(testFolder));

            // Act & Assert
            assertThrows(ForbiddenException.class, () -> trashService.permanentlyDeleteFolder(folderId, httpRequest));
            verify(folderRepository, never()).delete(any(Folder.class));
        }
    }

    @Test
    void permanentlyDeleteFolder_NotOwner_ThrowsForbiddenException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            UUID otherUserId = UUID.randomUUID();
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(otherUserId);
            when(folderRepository.findById(folderId)).thenReturn(Optional.of(testFolder));

            // Act & Assert
            assertThrows(ForbiddenException.class, () -> trashService.permanentlyDeleteFolder(folderId, httpRequest));
            verify(folderRepository, never()).delete(any(Folder.class));
        }
    }
}
