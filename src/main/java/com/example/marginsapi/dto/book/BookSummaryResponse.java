package com.example.marginsapi.dto.book;

import java.util.List;

public record BookSummaryResponse(
        String googleBooksId,
        String title,
        String subtitle,
        List<String> authors,
        String thumbnailUrl,
        String publishedDate,
        Double averageRating,
        Integer ratingsCount
) {
}
