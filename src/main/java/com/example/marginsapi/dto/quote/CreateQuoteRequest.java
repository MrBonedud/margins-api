package com.example.marginsapi.dto.quote;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateQuoteRequest(
        @NotBlank @Size(max = 2000) String text,
        @Min(1) Integer pageNumber,
        @Size(max = 5000) String note
) {
}
