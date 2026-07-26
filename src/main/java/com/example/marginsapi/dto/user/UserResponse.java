package com.example.marginsapi.dto.user;

import com.example.marginsapi.model.Role;

import java.util.Set;

public record UserResponse(
        Long id,
        String email,
        String displayName,
        String bio,
        String avatarUrl,
        Set<Role> roles
) {
}
