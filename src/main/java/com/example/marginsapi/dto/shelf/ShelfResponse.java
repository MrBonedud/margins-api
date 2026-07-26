package com.example.marginsapi.dto.shelf;

import java.time.Instant;

public record ShelfResponse(
        Long id,
        String name,
        String description,
        boolean publicShelf,
        boolean defaultShelf,
        Instant createdAt,
        Instant updatedAt
) {
}