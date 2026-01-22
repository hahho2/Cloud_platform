package com.cloudstorage.service;

import com.cloudstorage.dto.folder.CreateFolderRequest;
import com.cloudstorage.dto.folder.FolderResponse;
import com.cloudstorage.exception.BadRequestException;
import com.cloudstorage.exception.ForbiddenException;
import com.cloudstorage.exception.ResourceNotFoundException;
import com.cloudstorage.model.Folder;
import com.cloudstorage.repository.FolderRepository;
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
class FolderServiceTest {

    @Mock
    private FolderRepository folderRepository;

    @Mock
    private ActivityService activityService;

    @Mock
    private ShareService shareService;

    @Mock
    private HttpServletRequest httpRequest;

    @InjectMocks
    private FolderService folderService;

    private UUID userId;
    private UUID folderId;
    private UUID parentFolderId;
    private Folder testFolder;
    private Folder parentFolder;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        folderId = UUID.randomUUID();
        parentFolderId = UUID.randomUUID();

        testFolder = new Folder();
        testFolder.setId(folderId);
        testFolder.setName("TestFolder");
        testFolder.setOwnerId(userId);
        testFolder.setParentId(parentFolderId);
        testFolder.setCreatedAt(Instant.now());
        testFolder.setUpdatedAt(Instant.now());

        parentFolder = new Folder();
        parentFolder.setId(parentFolderId);
        parentFolder.setName("ParentFolder");
        parentFolder.setOwnerId(userId);
    }

    @Test
    void createFolder_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            CreateFolderRequest request = new CreateFolderRequest("NewFolder", parentFolderId);

            when(folderRepository.findById(parentFolderId)).thenReturn(Optional.of(parentFolder));
            when(folderRepository.existsByOwnerIdAndNameAndParentIdAndDeletedAtIsNull(userId, "NewFolder", parentFolderId))
                .thenReturn(false);
            when(folderRepository.save(any(Folder.class))).thenReturn(testFolder);

            // Act
            FolderResponse response = folderService.createFolder(request, httpRequest);

            // Assert
            assertNotNull(response);
            assertEquals(testFolder.getId(), response.id());
            assertEquals(testFolder.getName(), response.name());
            verify(folderRepository).save(any(Folder.class));
            verify(activityService).logActivity(eq(userId), eq("CREATE"), eq("folder"), any(UUID.class), anyString(), eq(httpRequest));
        }
    }

    @Test
    void createFolder_AtRootLevel_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            CreateFolderRequest request = new CreateFolderRequest("RootFolder", null);

            when(folderRepository.existsByOwnerIdAndNameAndParentIdAndDeletedAtIsNull(userId, "RootFolder", null))
                .thenReturn(false);
            when(folderRepository.save(any(Folder.class))).thenReturn(testFolder);

            // Act
            FolderResponse response = folderService.createFolder(request, httpRequest);

            // Assert
            assertNotNull(response);
            verify(folderRepository, never()).findById(any());
            verify(folderRepository).save(any(Folder.class));
        }
    }

    @Test
    void createFolder_ParentNotFound_ThrowsResourceNotFoundException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            CreateFolderRequest request = new CreateFolderRequest("NewFolder", parentFolderId);

            when(folderRepository.findById(parentFolderId)).thenReturn(Optional.empty());

            // Act & Assert
            assertThrows(ResourceNotFoundException.class, () -> folderService.createFolder(request, httpRequest));
            verify(folderRepository, never()).save(any(Folder.class));
        }
    }

    @Test
    void createFolder_NoWriteAccessToParent_ThrowsForbiddenException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            UUID otherUserId = UUID.randomUUID();
            parentFolder.setOwnerId(otherUserId);
            CreateFolderRequest request = new CreateFolderRequest("NewFolder", parentFolderId);

            when(folderRepository.findById(parentFolderId)).thenReturn(Optional.of(parentFolder));
            when(shareService.hasPermission(userId, parentFolderId, "folder", "write")).thenReturn(false);

            // Act & Assert
            assertThrows(ForbiddenException.class, () -> folderService.createFolder(request, httpRequest));
            verify(folderRepository, never()).save(any(Folder.class));
        }
    }

    @Test
    void createFolder_DuplicateName_ThrowsBadRequestException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            CreateFolderRequest request = new CreateFolderRequest("ExistingFolder", parentFolderId);

            when(folderRepository.findById(parentFolderId)).thenReturn(Optional.of(parentFolder));
            when(folderRepository.existsByOwnerIdAndNameAndParentIdAndDeletedAtIsNull(userId, "ExistingFolder", parentFolderId))
                .thenReturn(true);

            // Act & Assert
            assertThrows(BadRequestException.class, () -> folderService.createFolder(request, httpRequest));
            verify(folderRepository, never()).save(any(Folder.class));
        }
    }

    @Test
    void getFolder_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(folderRepository.findById(folderId)).thenReturn(Optional.of(testFolder));

            // Act
            FolderResponse response = folderService.getFolder(folderId, httpRequest);

            // Assert
            assertNotNull(response);
            assertEquals(folderId, response.id());
            assertEquals("TestFolder", response.name());
            verify(folderRepository).findById(folderId);
        }
    }

    @Test
    void getFolder_NotFound_ThrowsResourceNotFoundException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(folderRepository.findById(folderId)).thenReturn(Optional.empty());

            // Act & Assert
            assertThrows(ResourceNotFoundException.class, () -> folderService.getFolder(folderId, httpRequest));
        }
    }

    @Test
    void getFolder_NoAccess_ThrowsForbiddenException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            UUID otherUserId = UUID.randomUUID();
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(otherUserId);
            when(folderRepository.findById(folderId)).thenReturn(Optional.of(testFolder));
            when(shareService.hasPermission(otherUserId, folderId, "folder", "read")).thenReturn(false);

            // Act & Assert
            assertThrows(ForbiddenException.class, () -> folderService.getFolder(folderId, httpRequest));
        }
    }

    @Test
    void getFolder_NotOwnerButHasReadPermission_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            UUID otherUserId = UUID.randomUUID();
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(otherUserId);
            when(folderRepository.findById(folderId)).thenReturn(Optional.of(testFolder));
            when(shareService.hasPermission(otherUserId, folderId, "folder", "read")).thenReturn(true);

            // Act
            FolderResponse response = folderService.getFolder(folderId, httpRequest);

            // Assert
            assertNotNull(response);
            assertEquals(folderId, response.id());
        }
    }

    @Test
    void getFoldersInFolder_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            Folder folder1 = new Folder();
            folder1.setId(UUID.randomUUID());
            folder1.setName("Folder1");
            folder1.setOwnerId(userId);
            folder1.setParentId(parentFolderId);

            Folder folder2 = new Folder();
            folder2.setId(UUID.randomUUID());
            folder2.setName("Folder2");
            folder2.setOwnerId(userId);
            folder2.setParentId(parentFolderId);

            when(folderRepository.findById(parentFolderId)).thenReturn(Optional.of(parentFolder));
            when(folderRepository.findByOwnerIdAndParentIdAndDeletedAtIsNull(userId, parentFolderId))
                .thenReturn(Arrays.asList(folder1, folder2));

            // Act
            List<FolderResponse> responses = folderService.getFoldersInFolder(parentFolderId);

            // Assert
            assertNotNull(responses);
            assertEquals(2, responses.size());
            verify(folderRepository).findByOwnerIdAndParentIdAndDeletedAtIsNull(userId, parentFolderId);
        }
    }

    @Test
    void getFoldersInFolder_RootLevel_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(folderRepository.findByOwnerIdAndParentIdAndDeletedAtIsNull(userId, null))
                .thenReturn(Arrays.asList(testFolder));

            // Act
            List<FolderResponse> responses = folderService.getFoldersInFolder(null);

            // Assert
            assertNotNull(responses);
            assertEquals(1, responses.size());
            verify(folderRepository, never()).findById(any());
        }
    }

    @Test
    void getFoldersInFolder_ParentNotFound_ThrowsResourceNotFoundException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(folderRepository.findById(parentFolderId)).thenReturn(Optional.empty());

            // Act & Assert
            assertThrows(ResourceNotFoundException.class, () -> folderService.getFoldersInFolder(parentFolderId));
        }
    }

    @Test
    void deleteFolder_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(folderRepository.findById(folderId)).thenReturn(Optional.of(testFolder));
            when(folderRepository.save(any(Folder.class))).thenReturn(testFolder);

            // Act
            folderService.deleteFolder(folderId, httpRequest);

            // Assert
            verify(folderRepository).save(argThat(folder -> folder.getDeletedAt() != null));
            verify(activityService).logActivity(eq(userId), eq("DELETE"), eq("folder"), eq(folderId), anyString(), eq(httpRequest));
        }
    }

    @Test
    void deleteFolder_NotOwner_ThrowsForbiddenException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            UUID otherUserId = UUID.randomUUID();
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(otherUserId);
            when(folderRepository.findById(folderId)).thenReturn(Optional.of(testFolder));

            // Act & Assert
            assertThrows(ForbiddenException.class, () -> folderService.deleteFolder(folderId, httpRequest));
            verify(folderRepository, never()).save(any(Folder.class));
        }
    }

    @Test
    void deleteFolder_NotFound_ThrowsResourceNotFoundException() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(folderRepository.findById(folderId)).thenReturn(Optional.empty());

            // Act & Assert
            assertThrows(ResourceNotFoundException.class, () -> folderService.deleteFolder(folderId, httpRequest));
        }
    }
}
