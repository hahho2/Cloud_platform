package com.cloudstorage.dto.share;

import java.time.Instant;
import java.util.UUID;

public record ShareResponse(
    UUID id,
    UUID fileId,
    UUID folderId,
    UUID sharedWithId,
    String permission,
    Instant createdAt
) {}
