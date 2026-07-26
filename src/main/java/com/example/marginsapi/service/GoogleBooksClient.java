package com.example.marginsapi.service;

import com.example.marginsapi.config.BookApiProperties;
import com.example.marginsapi.common.exception.NotFoundException;
import com.example.marginsapi.dto.book.GoogleBooksSearchResponse;
import com.example.marginsapi.dto.book.GoogleBooksVolumeItem;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Service
public class GoogleBooksClient {

    private final RestClient restClient;
    private final String apiKey;

    public GoogleBooksClient(BookApiProperties properties) {
        // The base URL lives in configuration so we can change providers or environments without touching code.
        this.restClient = RestClient.create(properties.googleBooksBaseUrl());
        this.apiKey = properties.googleBooksApiKey();
    }

    @Cacheable(cacheNames = "googleBooksSearch", key = "#query + ':' + #pageable.pageNumber + ':' + #pageable.pageSize")
    public GoogleBooksSearchResponse searchBooks(String query, Pageable pageable) {
        int startIndex = pageable.getPageNumber() * pageable.getPageSize();
        Integer maxResults = Math.min(pageable.getPageSize(), 40);

        GoogleBooksSearchResponse response = restClient.get()
                .uri(uriBuilder -> {
                    var builder = uriBuilder
                            .path("/volumes")
                            .queryParam("q", query)
                            .queryParam("startIndex", startIndex)
                            .queryParam("maxResults", maxResults)
                            .queryParam("printType", "books")
                            .queryParam("projection", "full");
                    if (StringUtils.hasText(apiKey)) {
                        builder.queryParam("key", apiKey);
                    }
                    return builder.build();
                })
                .retrieve()
                .body(GoogleBooksSearchResponse.class);

        return response == null ? new GoogleBooksSearchResponse(0, null) : response;
    }

    private String buildRestrictedQuery(String query, String searchType) {
        if (searchType == null) {
            // Default: search across title, author, and subject when no explicit mode is given.
            return "intitle:" + query + " OR inauthor:" + query + " OR subject:" + query;
        }

        return switch (searchType.toLowerCase()) {
            case "author" -> "inauthor:" + query;
            case "subject" -> "subject:" + query;
            case "title" -> "intitle:" + query;
            default -> "intitle:" + query + " OR inauthor:" + query + " OR subject:" + query;
        };
    }

    @Cacheable(cacheNames = "googleBooksVolume", key = "#googleBooksId")
    public GoogleBooksVolumeItem fetchVolume(String googleBooksId) {
        try {
            return restClient.get()
                    .uri(uriBuilder -> {
                        var builder = uriBuilder.path("/volumes/{id}");
                        if (StringUtils.hasText(apiKey)) {
                            builder.queryParam("key", apiKey);
                        }
                        return builder.build(googleBooksId);
                    })
                    .retrieve()
                    .body(GoogleBooksVolumeItem.class);
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                throw new NotFoundException("Book not found");
            }
            throw ex;
        }
    }
}