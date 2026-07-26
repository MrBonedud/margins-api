package com.example.marginsapi.dto.book;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GoogleBooksVolumeItem(
        String id,
        GoogleBooksVolumeInfo volumeInfo
) {
}
