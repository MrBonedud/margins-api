package com.example.marginsapi.dto.book;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GoogleBooksSearchResponse(
        Integer totalItems,
        List<GoogleBooksVolumeItem> items
) {
}
