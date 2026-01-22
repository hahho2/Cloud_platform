package com.cloudstorage.controller;

import com.cloudstorage.dto.folder.CreateFolderRequest;
import com.cloudstorage.dto.folder.FolderResponse;
import com.cloudstorage.service.FolderService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/folders")
@RequiredArgsConstructor
@Validated
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Folders", description = "Folder management endpoints")
public class FolderController {

    private final FolderService folderService;

    @PostMapping
    public ResponseEntity<FolderResponse> createFolder(@Valid @RequestBody CreateFolderRequest request, HttpServletRequest httpRequest) {
        FolderResponse response = folderService.createFolder(request, httpRequest);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<FolderResponse> getFolder(@PathVariable Long id, HttpServletRequest httpRequest) {
        FolderResponse response = folderService.getFolder(UUID.fromString(String.valueOf(id)), httpRequest);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/contents")
    public ResponseEntity<Map<String, Object>> getFolderContents(@PathVariable Long id, HttpServletRequest httpRequest) {
        Map<String, Object> contents = folderService.getFolderContents(UUID.fromString(String.valueOf(id)), httpRequest);
        return ResponseEntity.ok(contents);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFolder(@PathVariable Long id, HttpServletRequest httpRequest) {
        folderService.deleteFolder(UUID.fromString(String.valueOf(id)), httpRequest);
        return ResponseEntity.noContent().build();
    }
}
