package com.cloudstorage.dto.share;

import java.time.Instant;
import java.util.UUID;

public record LinkShareResponse(
    UUID id,
    String token,
    UUID fileId,
    UUID folderId,
    Instant expiresAt,
    Integer accessCount
) {}
