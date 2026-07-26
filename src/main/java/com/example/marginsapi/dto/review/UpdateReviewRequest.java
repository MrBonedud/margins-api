package com.example.marginsapi.dto.review;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record UpdateReviewRequest(
        @Min(1) @Max(5) Integer rating,
        Boolean spoiler,
        @Size(max = 5000) String body
) {
}
