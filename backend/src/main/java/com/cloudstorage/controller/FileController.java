package com.cloudstorage.controller;

import com.cloudstorage.dto.file.CompleteUploadRequest;
import com.cloudstorage.dto.file.FileResponse;
import com.cloudstorage.dto.file.InitUploadRequest;
import com.cloudstorage.dto.file.InitUploadResponse;
import com.cloudstorage.service.FileService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
@Validated
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Files", description = "File management endpoints")
public class FileController {

    private final FileService fileService;

    @PostMapping("/init-upload")
    public ResponseEntity<InitUploadResponse> initUpload(@Valid @RequestBody InitUploadRequest request, HttpServletRequest httpRequest) {
        InitUploadResponse response = fileService.initUpload(request, httpRequest);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/complete-upload")
    public ResponseEntity<FileResponse> completeUpload(@Valid @RequestBody CompleteUploadRequest request, HttpServletRequest httpRequest) {
        FileResponse response = fileService.completeUpload(request, httpRequest);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<FileResponse> getFile(@PathVariable Long id, HttpServletRequest httpRequest) {
        FileResponse response = fileService.getFile(UUID.fromString(String.valueOf(id)), httpRequest);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<FileResponse> getDownloadUrl(@PathVariable Long id, HttpServletRequest httpRequest) {
        FileResponse response = fileService.getFile(UUID.fromString(String.valueOf(id)), httpRequest);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFile(@PathVariable Long id, HttpServletRequest httpRequest) {
        fileService.deleteFile(UUID.fromString(String.valueOf(id)), httpRequest);
        return ResponseEntity.noContent().build();
    }
}
