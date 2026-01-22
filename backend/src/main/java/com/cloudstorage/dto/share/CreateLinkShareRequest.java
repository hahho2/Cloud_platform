package com.cloudstorage.dto.share;

import java.time.Instant;
import java.util.UUID;

public record CreateLinkShareRequest(
    UUID fileId,
    
    UUID folderId,
    
    String password,
    
    Instant expiresAt,
    
    Integer maxAccessCount
) {
    public CreateLinkShareRequest {
        if (fileId == null && folderId == null) {
            throw new IllegalArgumentException("Either fileId or folderId must be provided");
        }
        if (fileId != null && folderId != null) {
            throw new IllegalArgumentException("Cannot specify both fileId and folderId");
        }
    }
}
