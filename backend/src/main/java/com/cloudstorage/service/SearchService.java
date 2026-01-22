package com.cloudstorage.service;

import com.cloudstorage.dto.file.FileResponse;
import com.cloudstorage.dto.folder.FolderResponse;
import com.cloudstorage.dto.search.SearchResponse;
import com.cloudstorage.model.File;
import com.cloudstorage.model.Folder;
import com.cloudstorage.repository.FileRepository;
import com.cloudstorage.repository.FolderRepository;
import com.cloudstorage.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SearchService {

    private final FileRepository fileRepository;
    private final FolderRepository folderRepository;

    @Transactional(readOnly = true)
    public SearchResponse search(String query) {
        UUID userId = SecurityUtils.getCurrentUserId();

        if (query == null || query.isBlank()) {
            return new SearchResponse(List.of(), List.of());
        }

        // Search files
        List<File> files = fileRepository.findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(
            userId, query);
        List<FileResponse> fileResponses = files.stream()
            .map(this::mapToFileResponse)
            .collect(Collectors.toList());

        // Search folders
        List<Folder> folders = folderRepository.findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(
            userId, query);
        List<FolderResponse> folderResponses = folders.stream()
            .map(this::mapToFolderResponse)
            .collect(Collectors.toList());

        log.debug("Search for '{}' returned {} files and {} folders for user {}", 
            query, fileResponses.size(), folderResponses.size(), userId);

        return new SearchResponse(fileResponses, folderResponses);
    }

    private FileResponse mapToFileResponse(File file) {
        return new FileResponse(
            file.getId(),
            file.getName(),
            file.getSizeBytes(),
            file.getMimeType(),
            file.getFolderId(),
            file.getOwnerId(),
            file.getUploadStatus().name(),
            file.getCreatedAt(),
            file.getUpdatedAt()
        );
    }

    private FolderResponse mapToFolderResponse(Folder folder) {
        return new FolderResponse(
            folder.getId(),
            folder.getName(),
            folder.getParentId(),
            folder.getOwnerId(),
            folder.getCreatedAt(),
            folder.getUpdatedAt()
        );
    }
}
