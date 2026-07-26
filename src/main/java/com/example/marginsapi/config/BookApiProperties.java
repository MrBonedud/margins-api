package com.example.marginsapi.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.books")
public record BookApiProperties(
        String googleBooksBaseUrl,
        String googleBooksApiKey,
        Duration cacheTtl
) {
}
