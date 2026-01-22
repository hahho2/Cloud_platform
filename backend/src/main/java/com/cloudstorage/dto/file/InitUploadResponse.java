package com.cloudstorage.dto.file;

import java.util.UUID;

public record InitUploadResponse(
    UUID fileId,
    String uploadUrl,
    String s3Key
) {}
