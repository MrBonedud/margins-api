package com.example.marginsapi.dto.book;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GoogleBooksImageLinks(
        String thumbnail,
        String smallThumbnail
) {
}
