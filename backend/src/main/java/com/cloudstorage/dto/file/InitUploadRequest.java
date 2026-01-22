package com.cloudstorage.dto.file;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record InitUploadRequest(
    @NotBlank(message = "File name is required")
    String name,
    
    @NotNull(message = "File size is required")
    @Positive(message = "File size must be positive")
    Long sizeBytes,
    
    @NotBlank(message = "MIME type is required")
    String mimeType,
    
    UUID folderId
) {}
