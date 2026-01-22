package com.cloudstorage.dto.file;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CompleteUploadRequest(
    @NotNull(message = "File ID is required")
    UUID fileId
) {}
