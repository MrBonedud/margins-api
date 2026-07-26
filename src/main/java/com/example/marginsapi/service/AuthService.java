package com.example.marginsapi.service;

import com.example.marginsapi.common.exception.BadRequestException;
import com.example.marginsapi.common.exception.ConflictException;
import com.example.marginsapi.common.exception.UnauthorizedException;
import com.example.marginsapi.config.JwtProperties;
import com.example.marginsapi.dto.auth.AuthResponse;
import com.example.marginsapi.dto.auth.LoginRequest;
import com.example.marginsapi.dto.auth.RegisterRequest;
import com.example.marginsapi.dto.user.UserResponse;
import com.example.marginsapi.model.Role;
import com.example.marginsapi.model.User;
import com.example.marginsapi.repository.UserRepository;
import com.example.marginsapi.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.HashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthService {

    // Refresh tokens are stored in Redis with a predictable key so they can be revoked and expire automatically.
    private static final String REFRESH_TOKEN_PREFIX = "refresh-token:";

    private final UserRepository userRepository;
    private final ShelfService shelfService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final StringRedisTemplate redisTemplate;

    public AuthResponse register(RegisterRequest request) {
        // Normalize email before checking uniqueness. This avoids treating the same address as different
        // just because the client used different casing or whitespace.
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email is already registered");
        }

        User user = User.builder()
                .email(email)
                .displayName(request.displayName().trim())
                .passwordHash(passwordEncoder.encode(request.password()))
                .roles(new HashSet<>(Set.of(Role.USER)))
                .build();
        user = userRepository.save(user);
        shelfService.createDefaultShelves(user);

        return issueTokens(user);
    }

    public AuthResponse login(LoginRequest request) {
        // We fetch the user from the database and compare the hashed password locally.
        // That keeps password verification inside the service instead of leaking it into the controller.
        User user = userRepository.findByEmailIgnoreCase(request.email().trim().toLowerCase())
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }

        return issueTokens(user);
    }

    public AuthResponse refresh(String refreshToken) {
        // A refresh token must both be a valid JWT and exist in Redis.
        // That gives us server-side revocation instead of trusting the token forever.
        if (!jwtService.isTokenValid(refreshToken, "refresh")) {
            throw new UnauthorizedException("Refresh token is invalid or expired");
        }

        String storedUserId = redisTemplate.opsForValue().get(refreshKey(refreshToken));
        if (storedUserId == null) {
            throw new UnauthorizedException("Refresh token is invalid or expired");
        }

        User user = userRepository.findById(Long.valueOf(storedUserId))
                .orElseThrow(() -> new BadRequestException("User no longer exists"));

        redisTemplate.delete(refreshKey(refreshToken));
        return issueTokens(user);
    }

    private AuthResponse issueTokens(User user) {
        // Access token is short-lived; refresh token is persisted separately so the client can rotate it.
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        redisTemplate.opsForValue().set(refreshKey(refreshToken), String.valueOf(user.getId()), jwtProperties.refreshTokenTtl());
        return new AuthResponse(accessToken, refreshToken, "Bearer", toResponse(user));
    }

    private UserResponse toResponse(User user) {
        // DTO mapping keeps JPA entities out of the API boundary.
        return new UserResponse(user.getId(), user.getEmail(), user.getDisplayName(), user.getBio(), user.getAvatarUrl(), Set.copyOf(user.getRoles()));
    }

    private String refreshKey(String refreshToken) {
        return REFRESH_TOKEN_PREFIX + refreshToken;
    }
}
