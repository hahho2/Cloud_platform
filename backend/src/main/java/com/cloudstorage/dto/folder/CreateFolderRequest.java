package com.cloudstorage.dto.folder;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record CreateFolderRequest(
    @NotBlank(message = "Folder name is required")
    String name,
    
    UUID parentId
) {}
