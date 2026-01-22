package com.cloudstorage.service;

import com.cloudstorage.dto.file.*;
import com.cloudstorage.exception.BadRequestException;
import com.cloudstorage.exception.ForbiddenException;
import com.cloudstorage.exception.ResourceNotFoundException;
import com.cloudstorage.model.File;
import com.cloudstorage.model.Folder;
import com.cloudstorage.model.User;
import com.cloudstorage.repository.FileRepository;
import java.net.URL;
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
public class FileService {

    private final FileRepository fileRepository;
    private final FolderRepository folderRepository;
    private final UserRepository userRepository;
    private final S3Util s3Util;
    private final ActivityService activityService;
    private final ShareService shareService;

    @Transactional
    public InitUploadResponse initUpload(InitUploadRequest request, HttpServletRequest httpRequest) {
        UUID userId = SecurityUtils.getCurrentUserId();
        
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        // Check storage quota
        if (user.getStorageUsedBytes() + request.sizeBytes() > user.getStorageLimitBytes()) {
            throw new BadRequestException("Storage quota exceeded");
        }

        // Validate folder if provided
        if (request.folderId() != null) {
            Folder folder = folderRepository.findById(request.folderId())
                .orElseThrow(() -> new ResourceNotFoundException("Folder not found"));
            
            if (!folder.getOwnerId().equals(userId) && 
                !shareService.hasPermission(userId, request.folderId(), "folder", "write")) {
                throw new ForbiddenException("No write access to folder");
            }
        }

        // Create file record
        File file = new File();
        file.setName(request.name());
        file.setSizeBytes(request.sizeBytes());
        file.setMimeType(request.mimeType());
        file.setFolderId(request.folderId());
        file.setOwnerId(userId);
        file.setUploadStatus(File.UploadStatus.INITIATED);
        
        String s3Key = generateS3Key(userId, file.getId(), request.name());
        file.setS3Key(s3Key);
        
        file.setCreatedAt(Instant.now());
        file.setUpdatedAt(Instant.now());

        file = fileRepository.save(file);

        // Generate presigned upload URL
        URL uploadUrlObj = s3Util.generatePresignedUploadUrl(s3Key);

        activityService.logActivity(userId, "INIT_UPLOAD", "file", file.getId(), 
            "Initiated upload: " + request.name(), httpRequest);

        log.info("Upload initiated for file: {} by user: {}", file.getId(), userId);

        return new InitUploadResponse(file.getId(), uploadUrlObj.toString(), s3Key);
    }

    @Transactional
    public FileResponse completeUpload(CompleteUploadRequest request, HttpServletRequest httpRequest) {
        UUID userId = SecurityUtils.getCurrentUserId();
        
        File file = fileRepository.findById(request.fileId())
            .orElseThrow(() -> new ResourceNotFoundException("File not found"));

        if (!file.getOwnerId().equals(userId)) {
            throw new ForbiddenException("Not authorized to complete this upload");
        }

        if (!"PENDING".equals(file.getUploadStatus())) {
            throw new BadRequestException("File upload already completed or failed");
        }

        // Verify file exists in S3
        if (file.getUploadStatus() != File.UploadStatus.INITIATED) {
            throw new BadRequestException("File upload is not in INITIATED state");
        }

        file.setUploadStatus(File.UploadStatus.COMPLETED);
        file.setUpdatedAt(Instant.now());
        file = fileRepository.save(file);

        // Update user storage usage
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setStorageUsedBytes(user.getStorageUsedBytes() + file.getSizeBytes());
        userRepository.save(user);

        activityService.logActivity(userId, "COMPLETE_UPLOAD", "file", file.getId(), 
            "Completed upload: " + file.getName(), httpRequest);

        log.info("Upload completed for file: {} by user: {}", file.getId(), userId);

        return mapToFileResponse(file);
    }

    @Transactional(readOnly = true)
    public FileResponse getFile(UUID fileId, HttpServletRequest httpRequest) {
        UUID userId = SecurityUtils.getCurrentUserId();
        
        File file = fileRepository.findById(fileId)
            .orElseThrow(() -> new ResourceNotFoundException("File not found"));

        if (!file.getOwnerId().equals(userId) && 
            !shareService.hasPermission(userId, fileId, "file", "read")) {
            throw new ForbiddenException("No access to this file");
        }

        return mapToFileResponse(file);
    }

    @Transactional(readOnly = true)
    public String downloadFile(UUID fileId, HttpServletRequest httpRequest) {
        UUID userId = SecurityUtils.getCurrentUserId();
        
        File file = fileRepository.findById(fileId)
            .orElseThrow(() -> new ResourceNotFoundException("File not found"));

        if (!file.getOwnerId().equals(userId) && 
            !shareService.hasPermission(userId, fileId, "file", "read")) {
            throw new ForbiddenException("No access to this file");
        }

        if (!"COMPLETED".equals(file.getUploadStatus())) {
            throw new BadRequestException("File upload not completed");
        }

        activityService.logActivity(userId, "DOWNLOAD", "file", fileId, 
            "Downloaded: " + file.getName(), httpRequest);

        return s3Util.generatePresignedDownloadUrl(file.getS3Key()).toString();
    }

    @Transactional
    public void deleteFile(UUID fileId, HttpServletRequest httpRequest) {
        UUID userId = SecurityUtils.getCurrentUserId();
        
        File file = fileRepository.findById(fileId)
            .orElseThrow(() -> new ResourceNotFoundException("File not found"));

        if (!file.getOwnerId().equals(userId)) {
            throw new ForbiddenException("Only owner can delete file");
        }

        // Mark as deleted (soft delete)
        file.setDeletedAt(Instant.now());
        file.setUpdatedAt(Instant.now());
        fileRepository.save(file);

        activityService.logActivity(userId, "DELETE", "file", fileId, 
            "Deleted: " + file.getName(), httpRequest);

        log.info("File deleted: {} by user: {}", fileId, userId);
    }

    @Transactional(readOnly = true)
    public List<FileResponse> searchFiles(String query) {
        UUID userId = SecurityUtils.getCurrentUserId();
        List<File> files = fileRepository.findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(
            userId, query);
        return files.stream()
            .map(this::mapToFileResponse)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<FileResponse> getFilesInFolder(UUID folderId, HttpServletRequest httpRequest) {
        UUID userId = SecurityUtils.getCurrentUserId();
        List<File> files = fileRepository.findByFolderIdAndDeletedAtIsNull(folderId);
        return files.stream()
            .filter(file -> file.getOwnerId().equals(userId) || 
                    shareService.hasPermission(userId, file.getId(), "file", "read"))
            .map(this::mapToFileResponse)
            .collect(Collectors.toList());
    }

    private String generateS3Key(UUID userId, UUID fileId, String fileName) {
        return String.format("users/%s/files/%s/%s", userId, fileId, fileName);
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
}
