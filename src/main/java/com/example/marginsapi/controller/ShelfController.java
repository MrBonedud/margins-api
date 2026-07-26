package com.example.marginsapi.controller;

import com.example.marginsapi.dto.shelf.CreateShelfRequest;
import com.example.marginsapi.dto.shelf.ShelfResponse;
import com.example.marginsapi.security.CustomUserPrincipal;
import com.example.marginsapi.service.ShelfService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/shelves")
@RequiredArgsConstructor
public class ShelfController {

    private final ShelfService shelfService;

    @PostMapping
    public ResponseEntity<ShelfResponse> createShelf(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody CreateShelfRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(shelfService.createShelf(principal.user().getId(), request));
    }

    @GetMapping("/me")
    public ResponseEntity<Page<ShelfResponse>> getMyShelves(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(shelfService.getMyShelves(principal.user().getId(), pageable));
    }

    @PostMapping("/{shelfId}/books/{bookId}")
    public ResponseEntity<Void> addBookToShelf(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long shelfId,
            @PathVariable Long bookId
    ) {
        shelfService.addBookToShelf(principal.user().getId(), shelfId, bookId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{shelfId}/books/{bookId}")
    public ResponseEntity<Void> removeBookFromShelf(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long shelfId,
            @PathVariable Long bookId
    ) {
        shelfService.removeBookFromShelf(principal.user().getId(), shelfId, bookId);
        return ResponseEntity.noContent().build();
    }
}
