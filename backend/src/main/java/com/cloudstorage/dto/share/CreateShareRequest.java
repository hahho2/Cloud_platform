package com.cloudstorage.dto.share;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CreateShareRequest(
    UUID fileId,
    
    UUID folderId,
    
    @NotBlank(message = "Shared with email is required")
    @Email(message = "Email must be valid")
    String sharedWithEmail,
    
    @NotNull(message = "Permission is required")
    String permission
) {
    public CreateShareRequest {
        if (fileId == null && folderId == null) {
            throw new IllegalArgumentException("Either fileId or folderId must be provided");
        }
        if (fileId != null && folderId != null) {
            throw new IllegalArgumentException("Cannot specify both fileId and folderId");
        }
    }
}
