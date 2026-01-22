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
@SuppressWarnings("null")
public class ShareService {

    private final ShareRepository shareRepository;
    private final FileRepository fileRepository;
    private final FolderRepository folderRepository;
    private final UserRepository userRepository;
    private final ActivityService activityService;

    @Transactional
    public ShareResponse createShare(CreateShareRequest request, HttpServletRequest httpRequest) {
        UUID userId = SecurityUtils.getCurrentUserId();

        // Find user to share with
        User sharedWithUser = userRepository.findByEmail(request.sharedWithEmail())
            .orElseThrow(() -> new ResourceNotFoundException("User not found: " + request.sharedWithEmail()));

        if (sharedWithUser.getId().equals(userId)) {
            throw new BadRequestException("Cannot share with yourself");
        }

        // Validate ownership and entity existence
        UUID fileId = request.fileId();
        UUID folderId = request.folderId();
        
        if (fileId != null) {
            File file = fileRepository.findById(fileId)
                .orElseThrow(() -> new ResourceNotFoundException("File not found"));
            
            if (!file.getOwnerId().equals(userId)) {
                throw new ForbiddenException("Only owner can share file");
            }

            // Check if already shared
            if (shareRepository.findByFileIdAndSharedWithId(fileId, sharedWithUser.getId()).isPresent()) {
                throw new BadRequestException("File already shared with this user");
            }
        } else {
            Folder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new ResourceNotFoundException("Folder not found"));
            
            if (!folder.getOwnerId().equals(userId)) {
                throw new ForbiddenException("Only owner can share folder");
            }

            // Check if already shared
            if (shareRepository.findByFolderIdAndSharedWithId(folderId, sharedWithUser.getId()).isPresent()) {
                throw new BadRequestException("Folder already shared with this user");
            }
        }

        // Validate permission
        String permissionStr = request.permission();
        Share.Permission permission;
        try {
            permission = Share.Permission.valueOf(permissionStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid permission. Must be 'OWNER', 'EDITOR', or 'VIEWER'");
        }

        Share share = new Share();
        share.setFileId(fileId);
        share.setFolderId(folderId);
        share.setSharedById(userId);
        share.setSharedWithId(sharedWithUser.getId());
        share.setPermission(permission);

        share = shareRepository.save(share);

        String entityType = fileId != null ? "file" : "folder";
        UUID entityId = fileId != null ? fileId : folderId;
        
        activityService.logActivity(userId, "SHARE", entityType, entityId, 
            "Shared with: " + request.sharedWithEmail(), httpRequest);

        log.info("Created share: {} for {} with user: {}", share.getId(), entityType, sharedWithUser.getEmail());

        return mapToShareResponse(share);
    }

    @Transactional(readOnly = true)
    public List<ShareResponse> getSharesForUser() {
        UUID userId = SecurityUtils.getCurrentUserId();
        List<Share> shares = shareRepository.findBySharedWithId(userId);
        return shares.stream()
            .map(this::mapToShareResponse)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public boolean hasPermission(UUID userId, UUID entityId, String entityType, String requiredPermission) {
        if ("file".equals(entityType)) {
            return shareRepository.findByFileIdAndSharedWithId(entityId, userId)
                .map(share -> evaluatePermission(share.getPermission(), requiredPermission))
                .orElse(false);
        } else if ("folder".equals(entityType)) {
            return shareRepository.findByFolderIdAndSharedWithId(entityId, userId)
                .map(share -> evaluatePermission(share.getPermission(), requiredPermission))
                .orElse(false);
        }
        return false;
    }

    private boolean evaluatePermission(Share.Permission permission, String requiredPermission) {
        if ("read".equals(requiredPermission)) {
            return true;
        }
        if ("write".equals(requiredPermission)) {
            return permission == Share.Permission.EDITOR;
        }
        return false;
    }

    public boolean checkPermission(UUID userId, UUID entityId, String entityType, String requiredPermission) {
        return hasPermission(userId, entityId, entityType, requiredPermission);
    }

    private ShareResponse mapToShareResponse(Share share) {
        return new ShareResponse(
            share.getId(),
            share.getFileId(),
            share.getFolderId(),
            share.getSharedWithId(),
            share.getPermission().name(),
            share.getCreatedAt()
        );
    }
}
