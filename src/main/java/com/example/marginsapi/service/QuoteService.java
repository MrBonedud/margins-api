package com.example.marginsapi.service;

import com.example.marginsapi.common.exception.BadRequestException;
import com.example.marginsapi.dto.quote.CreateQuoteRequest;
import com.example.marginsapi.dto.quote.QuoteResponse;
import com.example.marginsapi.dto.quote.UpdateQuoteRequest;
import com.example.marginsapi.model.Book;
import com.example.marginsapi.model.Quote;
import com.example.marginsapi.model.User;
import com.example.marginsapi.repository.QuoteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class QuoteService {

    private final QuoteRepository quoteRepository;
    private final DomainLookupService domainLookupService;

    @Transactional
    public QuoteResponse createQuote(Long userId, Long bookId, CreateQuoteRequest request) {
        User owner = domainLookupService.getUser(userId);
        Book book = domainLookupService.getBook(bookId);

        Quote quote = Quote.builder()
                .user(owner)
                .book(book)
                .text(normalizeRequiredText(request.text()))
                .pageNumber(request.pageNumber())
                .note(normalizeOptionalText(request.note()))
                .build();

        quote = quoteRepository.save(quote);
        return toResponse(quote);
    }

    @Transactional
    public QuoteResponse updateQuote(Long userId, Long quoteId, UpdateQuoteRequest request) {
        Quote quote = domainLookupService.getOwnedQuote(userId, quoteId);

        if (request.text() != null) {
            quote.setText(normalizeRequiredText(request.text()));
        }
        if (request.pageNumber() != null) {
            quote.setPageNumber(request.pageNumber());
        }
        if (request.note() != null) {
            quote.setNote(normalizeOptionalText(request.note()));
        }

        quote = quoteRepository.save(quote);
        return toResponse(quote);
    }

    @Transactional
    public void deleteQuote(Long userId, Long quoteId) {
        Quote quote = domainLookupService.getOwnedQuote(userId, quoteId);
        quoteRepository.delete(quote);
    }

    @Transactional(readOnly = true)
    public Page<QuoteResponse> getBookQuotes(Long bookId, Pageable pageable) {
        return quoteRepository.findAllByBook_Id(bookId, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<QuoteResponse> getMyQuotes(Long userId, Pageable pageable) {
        return quoteRepository.findAllByUser_Id(userId, pageable)
                .map(this::toResponse);
    }

    private QuoteResponse toResponse(Quote quote) {
        return new QuoteResponse(
                quote.getId(),
                quote.getBook().getId(),
                quote.getUser().getId(),
                quote.getText(),
                quote.getPageNumber(),
                quote.getNote(),
                quote.getCreatedAt(),
                quote.getUpdatedAt()
        );
    }

    private String normalizeRequiredText(String text) {
        if (text == null) {
            throw new BadRequestException("Quote text cannot be empty");
        }

        String normalized = text.trim();
        if (normalized.isBlank()) {
            throw new BadRequestException("Quote text cannot be empty");
        }

        return normalized;
    }

    private String normalizeOptionalText(String text) {
        if (text == null) {
            return null;
        }

        String normalized = text.trim();
        return normalized.isBlank() ? null : normalized;
    }
}
