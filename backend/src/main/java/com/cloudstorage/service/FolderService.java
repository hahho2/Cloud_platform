package com.cloudstorage.service;

import com.cloudstorage.dto.file.FileResponse;
import com.cloudstorage.dto.folder.CreateFolderRequest;
import com.cloudstorage.dto.folder.FolderResponse;
import com.cloudstorage.exception.BadRequestException;
import com.cloudstorage.exception.ForbiddenException;
import com.cloudstorage.exception.ResourceNotFoundException;
import com.cloudstorage.model.Folder;
import com.cloudstorage.repository.FolderRepository;
import com.cloudstorage.security.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@SuppressWarnings("null")
public class FolderService {

    private final FolderRepository folderRepository;
    private final ActivityService activityService;
    private final ShareService shareService;
    private final FileService fileService;

    @Transactional
    public FolderResponse createFolder(CreateFolderRequest request, HttpServletRequest httpRequest) {
        UUID userId = SecurityUtils.getCurrentUserId();

        // Validate parent folder if provided
        if (request.parentId() != null) {
            Folder parentFolder = folderRepository.findById(request.parentId())
                .orElseThrow(() -> new ResourceNotFoundException("Parent folder not found"));
            
            if (!parentFolder.getOwnerId().equals(userId) && 
                !shareService.hasPermission(userId, request.parentId(), "folder", "write")) {
                throw new ForbiddenException("No write access to parent folder");
            }
        }

        // Check for duplicate folder name
        if (folderRepository.existsByOwnerIdAndNameAndParentIdAndDeletedAtIsNull(
                userId, request.name(), request.parentId())) {
            throw new BadRequestException("Folder with this name already exists");
        }

        Folder folder = new Folder();
        folder.setName(request.name());
        folder.setParentId(request.parentId());
        folder.setOwnerId(userId);
        folder.setCreatedAt(Instant.now());
        folder.setUpdatedAt(Instant.now());

        folder = folderRepository.save(folder);

        activityService.logActivity(userId, "CREATE", "folder", folder.getId(), 
            "Created folder: " + request.name(), httpRequest);

        log.info("Folder created: {} by user: {}", folder.getId(), userId);

        return mapToFolderResponse(folder);
    }

    @Transactional(readOnly = true)
    public FolderResponse getFolder(UUID folderId, HttpServletRequest httpRequest) {
        UUID userId = SecurityUtils.getCurrentUserId();
        
        UUID id = folderId;
        Folder folder = folderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Folder not found"));

        if (!folder.getOwnerId().equals(userId) && 
            !shareService.hasPermission(userId, folderId, "folder", "read")) {
            throw new ForbiddenException("No access to this folder");
        }

        return mapToFolderResponse(folder);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getFolderContents(UUID folderId, HttpServletRequest httpRequest) {
        UUID userId = SecurityUtils.getCurrentUserId();
        
        Folder folder = folderRepository.findById(folderId)
            .orElseThrow(() -> new ResourceNotFoundException("Folder not found"));

        if (!folder.getOwnerId().equals(userId) && 
            !shareService.hasPermission(userId, folderId, "folder", "read")) {
            throw new ForbiddenException("No access to this folder");
        }

        List<FolderResponse> folders = getFoldersInFolder(folderId);
        List<FileResponse> files = fileService.getFilesInFolder(folderId, httpRequest);

        Map<String, Object> contents = new HashMap<>();
        contents.put("folder", mapToFolderResponse(folder));
        contents.put("folders", folders);
        contents.put("files", files);

        return contents;
    }

    @Transactional(readOnly = true)
    public List<FolderResponse> getFoldersInFolder(UUID parentId) {
        UUID userId = SecurityUtils.getCurrentUserId();

        // Validate parent folder access if not root
        if (parentId != null) {
            Folder parentFolder = folderRepository.findById(parentId)
                .orElseThrow(() -> new ResourceNotFoundException("Parent folder not found"));
            
            if (!parentFolder.getOwnerId().equals(userId) && 
                !shareService.hasPermission(userId, parentId, "folder", "read")) {
                throw new ForbiddenException("No access to this folder");
            }
        }

        List<Folder> folders = folderRepository.findByOwnerIdAndParentIdAndDeletedAtIsNull(userId, parentId);
        return folders.stream()
            .map(this::mapToFolderResponse)
            .collect(Collectors.toList());
    }

    @Transactional
    public void deleteFolder(UUID folderId, HttpServletRequest httpRequest) {
        UUID userId = SecurityUtils.getCurrentUserId();
        
        Folder folder = folderRepository.findById(folderId)
            .orElseThrow(() -> new ResourceNotFoundException("Folder not found"));

        if (!folder.getOwnerId().equals(userId)) {
            throw new ForbiddenException("Only owner can delete folder");
        }

        // Mark as deleted (soft delete)
        folder.setDeletedAt(Instant.now());
        folder.setUpdatedAt(Instant.now());
        folderRepository.save(folder);

        activityService.logActivity(userId, "DELETE", "folder", folderId, 
            "Deleted folder: " + folder.getName(), httpRequest);

        log.info("Folder deleted: {} by user: {}", folderId, userId);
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
