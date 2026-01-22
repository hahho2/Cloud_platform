package com.cloudstorage.dto.file;

import java.time.Instant;
import java.util.UUID;

public record FileResponse(
    UUID id,
    String name,
    Long sizeBytes,
    String mimeType,
    UUID folderId,
    UUID ownerId,
    String uploadStatus,
    Instant createdAt,
    Instant updatedAt
) {}
