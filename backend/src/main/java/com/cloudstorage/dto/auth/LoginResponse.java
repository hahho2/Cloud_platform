package com.cloudstorage.dto.auth;

public record LoginResponse(
    String accessToken,
    String refreshToken,
    UserResponse user
) {}
