package com.example.marginsapi.controller;

import com.example.marginsapi.dto.book.BookResponse;
import com.example.marginsapi.dto.book.BookSearchRequest;
import com.example.marginsapi.dto.book.BookSummaryResponse;
import com.example.marginsapi.security.CustomUserPrincipal;
import com.example.marginsapi.service.BookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/books")
@RequiredArgsConstructor
public class BookController {

    private final BookService bookService;

    @GetMapping
    public ResponseEntity<Page<BookSummaryResponse>> search(
            @Valid @ModelAttribute BookSearchRequest request,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(bookService.searchBooks(request.query(), pageable));
    }

    @GetMapping("/{googleBooksId}")
    public ResponseEntity<BookResponse> getBook(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable String googleBooksId
    ) {
        // This endpoint is the first place we persist a book locally if it is not already stored.
        BookResponse response = bookService.getOrCreateBook(googleBooksId);
        if (principal == null) {
            return ResponseEntity.ok(response);
        }

        return ResponseEntity.ok(bookService.getBookById(response.id(), principal.user().getId()));
    }
}
