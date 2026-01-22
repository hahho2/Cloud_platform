package com.cloudstorage.controller;

import com.cloudstorage.dto.file.FileResponse;
import com.cloudstorage.dto.folder.FolderResponse;
import com.cloudstorage.service.TrashService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/trash")
@RequiredArgsConstructor
@Validated
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Trash", description = "Trash management endpoints")
public class TrashController {

    private final TrashService trashService;

    @GetMapping
    public ResponseEntity<Map<String, Object>> getTrash() {
        Map<String, Object> trash = new HashMap<>();
        List<FileResponse> files = trashService.listTrashFiles();
        List<FolderResponse> folders = trashService.listTrashFolders();
        trash.put("files", files);
        trash.put("folders", folders);
        return ResponseEntity.ok(trash);
    }

    @PostMapping("/restore/{id}")
    public ResponseEntity<Void> restore(
            @PathVariable String id,
            @RequestParam String type,
            HttpServletRequest httpRequest) {
        UUID resourceId = UUID.fromString(id);
        if ("file".equalsIgnoreCase(type)) {
            trashService.restoreFile(resourceId, httpRequest);
        } else if ("folder".equalsIgnoreCase(type)) {
            trashService.restoreFolder(resourceId, httpRequest);
        }
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> permanentlyDelete(
            @PathVariable String id,
            @RequestParam String type,
            HttpServletRequest httpRequest) {
        UUID resourceId = UUID.fromString(id);
        if ("file".equalsIgnoreCase(type)) {
            trashService.permanentlyDeleteFile(resourceId, httpRequest);
        } else if ("folder".equalsIgnoreCase(type)) {
            trashService.permanentlyDeleteFolder(resourceId, httpRequest);
        }
        return ResponseEntity.noContent().build();
    }
}
