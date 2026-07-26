package com.example.marginsapi.service;

import com.example.marginsapi.common.exception.NotFoundException;
import com.example.marginsapi.model.Book;
import com.example.marginsapi.model.Quote;
import com.example.marginsapi.model.Review;
import com.example.marginsapi.model.Shelf;
import com.example.marginsapi.model.User;
import com.example.marginsapi.repository.BookRepository;
import com.example.marginsapi.repository.QuoteRepository;
import com.example.marginsapi.repository.ReviewRepository;
import com.example.marginsapi.repository.ShelfRepository;
import com.example.marginsapi.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DomainLookupService {

    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final ShelfRepository shelfRepository;
    private final QuoteRepository quoteRepository;
    private final ReviewRepository reviewRepository;

    public User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    public Book getBook(Long bookId) {
        return bookRepository.findById(bookId)
                .orElseThrow(() -> new NotFoundException("Book not found"));
    }

    public Shelf getOwnedShelf(Long userId, Long shelfId) {
        return shelfRepository.findByIdAndOwner_Id(shelfId, userId)
                .orElseThrow(() -> new NotFoundException("Shelf not found"));
    }

    public Review getOwnedReview(Long userId, Long reviewId) {
        return reviewRepository.findByIdAndUser_Id(reviewId, userId)
                .orElseThrow(() -> new NotFoundException("Review not found"));
    }

    public Quote getOwnedQuote(Long userId, Long quoteId) {
        return quoteRepository.findByIdAndUser_Id(quoteId, userId)
                .orElseThrow(() -> new NotFoundException("Quote not found"));
    }
}
