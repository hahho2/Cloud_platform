package com.cloudstorage.dto.search;

import com.cloudstorage.dto.file.FileResponse;
import com.cloudstorage.dto.folder.FolderResponse;

import java.util.List;

public record SearchResponse(
    List<FileResponse> files,
    List<FolderResponse> folders
) {}
