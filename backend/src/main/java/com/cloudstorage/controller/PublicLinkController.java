package com.cloudstorage.controller;

import com.cloudstorage.dto.share.CreateLinkShareRequest;
import com.cloudstorage.dto.share.LinkShareResponse;
import com.cloudstorage.service.LinkShareService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/links")
@RequiredArgsConstructor
@Validated
@Tag(name = "Public Links", description = "Public link sharing endpoints")
public class PublicLinkController {

    private final LinkShareService linkShareService;

    @PostMapping
    @SecurityRequirement(name = "Bearer Authentication")
    public ResponseEntity<LinkShareResponse> createLink(
            @Valid @RequestBody CreateLinkShareRequest request,
            HttpServletRequest httpRequest) {
        LinkShareResponse response = linkShareService.createLinkShare(request, httpRequest);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{token}")
    public ResponseEntity<LinkShareResponse> getLink(@PathVariable String token) {
        LinkShareResponse response = linkShareService.accessLinkShare(token, null);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{token}/access")
    public ResponseEntity<Map<String, String>> accessLink(
            @PathVariable String token,
            @RequestParam(required = false) String password) {
        linkShareService.accessLinkShare(token, password);
        return ResponseEntity.ok(Map.of("success", "true"));
    }
}
