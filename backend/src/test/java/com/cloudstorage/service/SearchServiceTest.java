package com.cloudstorage.service;

import com.cloudstorage.dto.file.FileResponse;
import com.cloudstorage.dto.folder.FolderResponse;
import com.cloudstorage.dto.search.SearchResponse;
import com.cloudstorage.model.File;
import com.cloudstorage.model.Folder;
import com.cloudstorage.repository.FileRepository;
import com.cloudstorage.repository.FolderRepository;
import com.cloudstorage.security.SecurityUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SearchServiceTest {

    @Mock
    private FileRepository fileRepository;

    @Mock
    private FolderRepository folderRepository;

    @InjectMocks
    private SearchService searchService;

    private UUID userId;
    private File testFile1;
    private File testFile2;
    private Folder testFolder1;
    private Folder testFolder2;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();

        testFile1 = new File();
        testFile1.setId(UUID.randomUUID());
        testFile1.setName("report.pdf");
        testFile1.setSizeBytes(1024L);
        testFile1.setMimeType("application/pdf");
        testFile1.setOwnerId(userId);
        testFile1.setUploadStatus(File.UploadStatus.COMPLETED);
        testFile1.setCreatedAt(Instant.now());
        testFile1.setUpdatedAt(Instant.now());

        testFile2 = new File();
        testFile2.setId(UUID.randomUUID());
        testFile2.setName("report_2024.pdf");
        testFile2.setSizeBytes(2048L);
        testFile2.setMimeType("application/pdf");
        testFile2.setOwnerId(userId);
        testFile2.setUploadStatus(File.UploadStatus.COMPLETED);
        testFile2.setCreatedAt(Instant.now());
        testFile2.setUpdatedAt(Instant.now());

        testFolder1 = new Folder();
        testFolder1.setId(UUID.randomUUID());
        testFolder1.setName("Reports");
        testFolder1.setOwnerId(userId);
        testFolder1.setCreatedAt(Instant.now());
        testFolder1.setUpdatedAt(Instant.now());

        testFolder2 = new Folder();
        testFolder2.setId(UUID.randomUUID());
        testFolder2.setName("Important Reports");
        testFolder2.setOwnerId(userId);
        testFolder2.setCreatedAt(Instant.now());
        testFolder2.setUpdatedAt(Instant.now());
    }

    @Test
    void search_WithMatchingFilesAndFolders_Success() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            String query = "report";

            when(fileRepository.findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(userId, query))
                .thenReturn(Arrays.asList(testFile1, testFile2));
            when(folderRepository.findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(userId, query))
                .thenReturn(Arrays.asList(testFolder1, testFolder2));

            // Act
            SearchResponse response = searchService.search(query);

            // Assert
            assertNotNull(response);
            assertEquals(2, response.files().size());
            assertEquals(2, response.folders().size());
            
            assertEquals("report.pdf", response.files().get(0).name());
            assertEquals("report_2024.pdf", response.files().get(1).name());
            assertEquals("Reports", response.folders().get(0).name());
            assertEquals("Important Reports", response.folders().get(1).name());

            verify(fileRepository).findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(userId, query);
            verify(folderRepository).findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(userId, query);
        }
    }

    @Test
    void search_WithNoMatches_ReturnsEmptyLists() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            String query = "nonexistent";

            when(fileRepository.findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(userId, query))
                .thenReturn(Collections.emptyList());
            when(folderRepository.findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(userId, query))
                .thenReturn(Collections.emptyList());

            // Act
            SearchResponse response = searchService.search(query);

            // Assert
            assertNotNull(response);
            assertTrue(response.files().isEmpty());
            assertTrue(response.folders().isEmpty());

            verify(fileRepository).findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(userId, query);
            verify(folderRepository).findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(userId, query);
        }
    }

    @Test
    void search_WithOnlyFileMatches_ReturnFilesOnly() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            String query = "pdf";

            when(fileRepository.findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(userId, query))
                .thenReturn(Arrays.asList(testFile1, testFile2));
            when(folderRepository.findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(userId, query))
                .thenReturn(Collections.emptyList());

            // Act
            SearchResponse response = searchService.search(query);

            // Assert
            assertNotNull(response);
            assertEquals(2, response.files().size());
            assertTrue(response.folders().isEmpty());
        }
    }

    @Test
    void search_WithOnlyFolderMatches_ReturnFoldersOnly() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            String query = "Important";

            when(fileRepository.findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(userId, query))
                .thenReturn(Collections.emptyList());
            when(folderRepository.findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(userId, query))
                .thenReturn(Arrays.asList(testFolder2));

            // Act
            SearchResponse response = searchService.search(query);

            // Assert
            assertNotNull(response);
            assertTrue(response.files().isEmpty());
            assertEquals(1, response.folders().size());
            assertEquals("Important Reports", response.folders().get(0).name());
        }
    }

    @Test
    void search_WithNullQuery_ReturnsEmptyLists() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);

            // Act
            SearchResponse response = searchService.search(null);

            // Assert
            assertNotNull(response);
            assertTrue(response.files().isEmpty());
            assertTrue(response.folders().isEmpty());

            verify(fileRepository, never()).findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(any(), any());
            verify(folderRepository, never()).findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(any(), any());
        }
    }

    @Test
    void search_WithBlankQuery_ReturnsEmptyLists() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);

            // Act
            SearchResponse response = searchService.search("   ");

            // Assert
            assertNotNull(response);
            assertTrue(response.files().isEmpty());
            assertTrue(response.folders().isEmpty());

            verify(fileRepository, never()).findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(any(), any());
            verify(folderRepository, never()).findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(any(), any());
        }
    }

    @Test
    void search_WithEmptyQuery_ReturnsEmptyLists() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);

            // Act
            SearchResponse response = searchService.search("");

            // Assert
            assertNotNull(response);
            assertTrue(response.files().isEmpty());
            assertTrue(response.folders().isEmpty());

            verify(fileRepository, never()).findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(any(), any());
            verify(folderRepository, never()).findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(any(), any());
        }
    }

    @Test
    void search_CaseInsensitiveMatching() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            String query = "REPORT";

            when(fileRepository.findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(userId, query))
                .thenReturn(Arrays.asList(testFile1));
            when(folderRepository.findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(userId, query))
                .thenReturn(Arrays.asList(testFolder1));

            // Act
            SearchResponse response = searchService.search(query);

            // Assert
            assertNotNull(response);
            assertEquals(1, response.files().size());
            assertEquals(1, response.folders().size());
            
            verify(fileRepository).findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(userId, query);
            verify(folderRepository).findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(userId, query);
        }
    }

    @Test
    void search_OnlyReturnsNonDeletedItems() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            String query = "report";

            // Repository methods already filter by deletedAtIsNull
            when(fileRepository.findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(userId, query))
                .thenReturn(Arrays.asList(testFile1)); // Only non-deleted
            when(folderRepository.findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(userId, query))
                .thenReturn(Arrays.asList(testFolder1)); // Only non-deleted

            // Act
            SearchResponse response = searchService.search(query);

            // Assert
            assertNotNull(response);
            assertEquals(1, response.files().size());
            assertEquals(1, response.folders().size());
            
            // Verify correct repository method is called (with deletedAtIsNull filter)
            verify(fileRepository).findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(userId, query);
            verify(folderRepository).findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(userId, query);
        }
    }

    @Test
    void search_MapsResponseFieldsCorrectly() {
        try (MockedStatic<SecurityUtils> mockedSecurityUtils = mockStatic(SecurityUtils.class)) {
            // Arrange
            mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            String query = "report";

            when(fileRepository.findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(userId, query))
                .thenReturn(Arrays.asList(testFile1));
            when(folderRepository.findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(userId, query))
                .thenReturn(Arrays.asList(testFolder1));

            // Act
            SearchResponse response = searchService.search(query);

            // Assert
            FileResponse fileResponse = response.files().get(0);
            assertEquals(testFile1.getId(), fileResponse.id());
            assertEquals(testFile1.getName(), fileResponse.name());
            assertEquals(testFile1.getSizeBytes(), fileResponse.sizeBytes());
            assertEquals(testFile1.getMimeType(), fileResponse.mimeType());
            assertEquals(testFile1.getOwnerId(), fileResponse.ownerId());
            assertEquals(testFile1.getUploadStatus(), fileResponse.uploadStatus());

            FolderResponse folderResponse = response.folders().get(0);
            assertEquals(testFolder1.getId(), folderResponse.id());
            assertEquals(testFolder1.getName(), folderResponse.name());
            assertEquals(testFolder1.getOwnerId(), folderResponse.ownerId());
        }
    }
}
