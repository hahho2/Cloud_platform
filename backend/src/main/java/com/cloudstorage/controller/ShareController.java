package com.cloudstorage.controller;

import com.cloudstorage.dto.share.CreateShareRequest;
import com.cloudstorage.dto.share.ShareResponse;
import com.cloudstorage.service.ShareService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/shares")
@RequiredArgsConstructor
@Validated
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Shares", description = "File and folder sharing endpoints")
public class ShareController {

    private final ShareService shareService;

    @PostMapping
    public ResponseEntity<ShareResponse> createShare(@Valid @RequestBody CreateShareRequest request, HttpServletRequest httpRequest) {
        ShareResponse response = shareService.createShare(request, httpRequest);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    public ResponseEntity<List<ShareResponse>> getMyShares() {
        List<ShareResponse> shares = shareService.getSharesForUser();
        return ResponseEntity.ok(shares);
    }
}
