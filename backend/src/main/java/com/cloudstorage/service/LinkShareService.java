package com.cloudstorage.service;

import com.cloudstorage.dto.share.CreateLinkShareRequest;
import com.cloudstorage.dto.share.LinkShareResponse;
import com.cloudstorage.exception.BadRequestException;
import com.cloudstorage.exception.ForbiddenException;
import com.cloudstorage.exception.ResourceNotFoundException;
import com.cloudstorage.exception.UnauthorizedException;
import com.cloudstorage.model.File;
import com.cloudstorage.model.Folder;
import com.cloudstorage.model.LinkShare;
import com.cloudstorage.repository.FileRepository;
import com.cloudstorage.repository.FolderRepository;
import com.cloudstorage.repository.LinkShareRepository;
import com.cloudstorage.security.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@SuppressWarnings("null")
public class LinkShareService {

    private final LinkShareRepository linkShareRepository;
    private final FileRepository fileRepository;
    private final FolderRepository folderRepository;
    private final PasswordEncoder passwordEncoder;
    private final ActivityService activityService;

    @Transactional
    public LinkShareResponse createLinkShare(CreateLinkShareRequest request, HttpServletRequest httpRequest) {
        UUID userId = SecurityUtils.getCurrentUserId();

        // Validate ownership and entity existence
        if (request.fileId() != null) {
            File file = fileRepository.findById(request.fileId())
                .orElseThrow(() -> new ResourceNotFoundException("File not found"));
            
            if (!file.getOwnerId().equals(userId)) {
                throw new ForbiddenException("Only owner can create link share");
            }
        } else {
            Folder folder = folderRepository.findById(request.folderId())
                .orElseThrow(() -> new ResourceNotFoundException("Folder not found"));
            
            if (!folder.getOwnerId().equals(userId)) {
                throw new ForbiddenException("Only owner can create link share");
            }
        }

        // Validate expiration
        if (request.expiresAt() != null && request.expiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("Expiration date must be in the future");
        }

        LinkShare linkShare = new LinkShare();
        linkShare.setFileId(request.fileId());
        linkShare.setFolderId(request.folderId());
        linkShare.setCreatedById(userId);
        linkShare.setToken(generateToken());
        
        if (request.password() != null && !request.password().isBlank()) {
            linkShare.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        
        linkShare.setExpiresAt(request.expiresAt());
        linkShare.setMaxAccessCount(request.maxAccessCount() != null ? request.maxAccessCount().longValue() : null);
        linkShare.setAccessCount(0L);
        linkShare.setCreatedAt(Instant.now());

        linkShare = linkShareRepository.save(linkShare);

        String entityType = request.fileId() != null ? "file" : "folder";
        UUID entityId = request.fileId() != null ? request.fileId() : request.folderId();
        
        activityService.logActivity(userId, "CREATE_LINK_SHARE", entityType, entityId, 
            "Created link share", httpRequest);

        log.info("Created link share: {} for {}", linkShare.getId(), entityType);

        return mapToLinkShareResponse(linkShare);
    }

    @Transactional
    public LinkShareResponse accessLinkShare(String token, String password) {
        LinkShare linkShare = linkShareRepository.findByToken(token)
            .orElseThrow(() -> new ResourceNotFoundException("Link share not found"));

        // Validate access
        validateAccess(linkShare, password);

        // Increment access count
        linkShare.setAccessCount(linkShare.getAccessCount() + 1);
        linkShare = linkShareRepository.save(linkShare);

        log.info("Link share accessed: {}", linkShare.getId());

        return mapToLinkShareResponse(linkShare);
    }

    @Transactional(readOnly = true)
    public void validateAccess(LinkShare linkShare, String password) {
        // Check expiration
        if (linkShare.getExpiresAt() != null && linkShare.getExpiresAt().isBefore(Instant.now())) {
            throw new UnauthorizedException("Link has expired");
        }

        // Check max access count
        if (linkShare.getMaxAccessCount() != null && 
            linkShare.getAccessCount() >= linkShare.getMaxAccessCount()) {
            throw new UnauthorizedException("Link access limit reached");
        }

        // Check password
        if (linkShare.getPasswordHash() != null) {
            if (password == null || password.isBlank()) {
                throw new UnauthorizedException("Password required");
            }
            if (!passwordEncoder.matches(password, linkShare.getPasswordHash())) {
                throw new UnauthorizedException("Invalid password");
            }
        }
    }

    private String generateToken() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private LinkShareResponse mapToLinkShareResponse(LinkShare linkShare) {
        return new LinkShareResponse(
            linkShare.getId(),
            linkShare.getToken(),
            linkShare.getFileId(),
            linkShare.getFolderId(),
            linkShare.getExpiresAt(),
            linkShare.getAccessCount() != null ? linkShare.getAccessCount().intValue() : 0
        );
    }
}
