package com.cloudstorage.dto.auth;

import java.util.UUID;

public record UserResponse(
    UUID id,
    String email,
    String fullName,
    Long storageUsedBytes,
    Long storageLimitBytes
) {}
