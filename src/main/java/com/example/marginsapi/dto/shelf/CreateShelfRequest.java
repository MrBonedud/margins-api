package com.example.marginsapi.dto.shelf;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateShelfRequest(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 500) String description,
        boolean publicShelf
) {
}