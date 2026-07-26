package com.example.marginsapi.dto.quote;

import java.time.Instant;

public record QuoteResponse(
        Long id,
        Long bookId,
        Long userId,
        String text,
        Integer pageNumber,
        String note,
        Instant createdAt,
        Instant updatedAt
) {
}
