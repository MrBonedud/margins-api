package com.example.marginsapi.controller;

import com.example.marginsapi.dto.quote.CreateQuoteRequest;
import com.example.marginsapi.dto.quote.QuoteResponse;
import com.example.marginsapi.dto.quote.UpdateQuoteRequest;
import com.example.marginsapi.security.CustomUserPrincipal;
import com.example.marginsapi.service.QuoteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class QuoteController {

    private final QuoteService quoteService;

    @PostMapping("/books/{bookId}/quotes")
    public ResponseEntity<QuoteResponse> createQuote(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long bookId,
            @Valid @RequestBody CreateQuoteRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(quoteService.createQuote(principal.user().getId(), bookId, request));
    }

    @PatchMapping("/quotes/{quoteId}")
    public ResponseEntity<QuoteResponse> updateQuote(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long quoteId,
            @Valid @RequestBody UpdateQuoteRequest request
    ) {
        return ResponseEntity.ok(quoteService.updateQuote(principal.user().getId(), quoteId, request));
    }

    @DeleteMapping("/quotes/{quoteId}")
    public ResponseEntity<Void> deleteQuote(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long quoteId
    ) {
        quoteService.deleteQuote(principal.user().getId(), quoteId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/books/{bookId}/quotes")
    public ResponseEntity<Page<QuoteResponse>> getBookQuotes(
            @PathVariable Long bookId,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(quoteService.getBookQuotes(bookId, pageable));
    }

    @GetMapping("/quotes/me")
    public ResponseEntity<Page<QuoteResponse>> getMyQuotes(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(quoteService.getMyQuotes(principal.user().getId(), pageable));
    }
}
