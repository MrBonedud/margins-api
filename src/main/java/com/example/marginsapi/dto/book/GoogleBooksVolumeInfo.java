package com.example.marginsapi.dto.book;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GoogleBooksVolumeInfo(
        String title,
        String subtitle,
        String description,
        List<String> authors,
        List<String> categories,
        String publisher,
        String publishedDate,
        Integer pageCount,
        String language,
        String infoLink,
        Double averageRating,
        Integer ratingsCount,
        GoogleBooksImageLinks imageLinks
) {
}
