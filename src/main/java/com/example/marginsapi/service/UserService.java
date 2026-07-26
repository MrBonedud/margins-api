package com.example.marginsapi.service;

import com.example.marginsapi.common.exception.NotFoundException;
import com.example.marginsapi.dto.user.UpdateProfileRequest;
import com.example.marginsapi.dto.user.UserResponse;
import com.example.marginsapi.model.User;
import com.example.marginsapi.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public UserResponse getProfile(Long userId) {
        // Read-only transactions are a small but useful guardrail: they make the intent explicit
        // and let Hibernate optimize for a query-only path.
        return toResponse(findUser(userId));
    }

    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        // We load the user from the database first so the update is always based on persisted state,
        // not on whatever the client claims to know about the current user.
        User user = findUser(userId);
        if (request.displayName() != null) {
            user.setDisplayName(request.displayName().trim());
        }
        if (request.bio() != null) {
            user.setBio(request.bio().trim());
        }
        if (request.avatarUrl() != null) {
            user.setAvatarUrl(request.avatarUrl().trim());
        }
        return toResponse(user);
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    private UserResponse toResponse(User user) {
        // The response is a DTO, not the entity itself. That prevents leaking persistence details to the API.
        return new UserResponse(user.getId(), user.getEmail(), user.getDisplayName(), user.getBio(), user.getAvatarUrl(), Set.copyOf(user.getRoles()));
    }
}
