package com.example.marginsapi.dto.book;

import jakarta.validation.constraints.NotBlank;

public record BookSearchRequest(
        @NotBlank String query
) {
}