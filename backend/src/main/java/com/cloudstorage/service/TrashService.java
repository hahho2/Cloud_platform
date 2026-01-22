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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@SuppressWarnings("null")
public class TrashService {

    private final FileRepository fileRepository;
    private final FolderRepository folderRepository;
    private final UserRepository userRepository;
    private final S3Util s3Util;
    private final ActivityService activityService;

    @Transactional(readOnly = true)
    public List<FileResponse> listTrashFiles() {
        UUID userId = SecurityUtils.getCurrentUserId();
        List<File> files = fileRepository.findByOwnerIdAndDeletedAtIsNotNull(userId);
        return files.stream()
            .map(this::mapToFileResponse)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<FolderResponse> listTrashFolders() {
        UUID userId = SecurityUtils.getCurrentUserId();
        List<Folder> folders = folderRepository.findByOwnerIdAndDeletedAtIsNotNull(userId);
        return folders.stream()
            .map(this::mapToFolderResponse)
            .collect(Collectors.toList());
    }

    @Transactional
    public FileResponse restoreFile(UUID fileId, HttpServletRequest httpRequest) {
        UUID userId = SecurityUtils.getCurrentUserId();
        
        UUID id = fileId;
        File file = fileRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("File not found"));

        if (!file.getOwnerId().equals(userId)) {
            throw new ForbiddenException("Only owner can restore file");
        }

        if (file.getDeletedAt() == null) {
            throw new ForbiddenException("File is not in trash");
        }

        file.setDeletedAt(null);
        file.setUpdatedAt(Instant.now());
        file = fileRepository.save(file);

        activityService.logActivity(userId, "RESTORE", "file", fileId, 
            "Restored file: " + file.getName(), httpRequest);

        log.info("File restored: {} by user: {}", fileId, userId);

        return mapToFileResponse(file);
    }

    @Transactional
    public FolderResponse restoreFolder(UUID folderId, HttpServletRequest httpRequest) {
        UUID userId = SecurityUtils.getCurrentUserId();
        
        UUID id = folderId;
        Folder folder = folderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Folder not found"));

        if (!folder.getOwnerId().equals(userId)) {
            throw new ForbiddenException("Only owner can restore folder");
        }

        if (folder.getDeletedAt() == null) {
            throw new ForbiddenException("Folder is not in trash");
        }

        folder.setDeletedAt(null);
        folder.setUpdatedAt(Instant.now());
        folder = folderRepository.save(folder);

        activityService.logActivity(userId, "RESTORE", "folder", folderId, 
            "Restored folder: " + folder.getName(), httpRequest);

        log.info("Folder restored: {} by user: {}", folderId, userId);

        return mapToFolderResponse(folder);
    }

    @Transactional
    public void permanentlyDeleteFile(UUID fileId, HttpServletRequest httpRequest) {
        UUID userId = SecurityUtils.getCurrentUserId();
        
        UUID id = fileId;
        File file = fileRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("File not found"));

        if (!file.getOwnerId().equals(userId)) {
            throw new ForbiddenException("Only owner can permanently delete file");
        }

        if (file.getDeletedAt() == null) {
            throw new ForbiddenException("File must be in trash to permanently delete");
        }

        // Delete from S3
        if (file.getS3Key() != null) {
            s3Util.deleteObject(file.getS3Key());
        }

        // Update user storage usage
        UUID uid = userId;
        User user = userRepository.findById(uid)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setStorageUsedBytes(user.getStorageUsedBytes() - file.getSizeBytes());
        userRepository.save(user);

        // Delete from database
        fileRepository.delete(file);

        activityService.logActivity(userId, "PERMANENT_DELETE", "file", fileId, 
            "Permanently deleted: " + file.getName(), httpRequest);

        log.info("File permanently deleted: {} by user: {}", fileId, userId);
    }

    @Transactional
    public void permanentlyDeleteFolder(UUID folderId, HttpServletRequest httpRequest) {
        UUID userId = SecurityUtils.getCurrentUserId();
        
        UUID id = folderId;
        Folder folder = folderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Folder not found"));

        if (!folder.getOwnerId().equals(userId)) {
            throw new ForbiddenException("Only owner can permanently delete folder");
        }

        if (folder.getDeletedAt() == null) {
            throw new ForbiddenException("Folder must be in trash to permanently delete");
        }

        // Delete from database
        folderRepository.delete(folder);

        activityService.logActivity(userId, "PERMANENT_DELETE", "folder", folderId, 
            "Permanently deleted: " + folder.getName(), httpRequest);

        log.info("Folder permanently deleted: {} by user: {}", folderId, userId);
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
