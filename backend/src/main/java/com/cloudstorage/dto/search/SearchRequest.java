package com.cloudstorage.dto.search;

import jakarta.validation.constraints.NotBlank;

public record SearchRequest(
    @NotBlank(message = "Search query is required")
    String query
) {}
