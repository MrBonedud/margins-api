package com.example.marginsapi.controller;

import com.example.marginsapi.dto.user.UpdateProfileRequest;
import com.example.marginsapi.dto.user.UserResponse;
import com.example.marginsapi.security.CustomUserPrincipal;
import com.example.marginsapi.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(@AuthenticationPrincipal CustomUserPrincipal principal) {
        // The controller does not fetch data itself; it only passes the authenticated user's id to the service.
        // That keeps business logic and database access out of the web layer.
        return ResponseEntity.ok(userService.getProfile(principal.user().getId()));
    }

    @PatchMapping("/me")
    public ResponseEntity<UserResponse> updateProfile(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        // We trust the authenticated user identity from Spring Security, not from the request body.
        // The request body only carries editable profile fields, and Bean Validation handles basic input checks.
        return ResponseEntity.ok(userService.updateProfile(principal.user().getId(), request));
    }
}
