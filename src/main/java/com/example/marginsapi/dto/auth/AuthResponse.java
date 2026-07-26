package com.example.marginsapi.dto.auth;

import com.example.marginsapi.dto.user.UserResponse;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        UserResponse user
) {
}
