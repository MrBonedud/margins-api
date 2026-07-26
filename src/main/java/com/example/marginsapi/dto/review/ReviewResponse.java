package com.example.marginsapi.dto.review;

import java.time.Instant;

public record ReviewResponse(
        Long id,
        Long bookId,
        Long userId,
        Integer rating,
        boolean spoiler,
        String body,
        Instant createdAt,
        Instant updatedAt
) {
}
