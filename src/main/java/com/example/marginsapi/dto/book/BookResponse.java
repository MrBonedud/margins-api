package com.example.marginsapi.dto.book;

import com.example.marginsapi.dto.review.ReviewResponse;

import java.util.List;

public record BookResponse(
        Long id,
        String googleBooksId,
        String title,
        String subtitle,
        String description,
        String thumbnailUrl,
        String smallThumbnailUrl,
        List<String> authors,
        List<String> categories,
        String publisher,
        String publishedDate,
        Integer pageCount,
        String language,
        String infoLink,
        Double averageRating,
        Integer ratingsCount,
        long reviewCount,
        long quoteCount,
        ReviewResponse myReview,
        List<Long> shelfIds
) {
}
