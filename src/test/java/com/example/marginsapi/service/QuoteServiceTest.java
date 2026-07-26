package com.example.marginsapi.service;

import com.example.marginsapi.common.exception.BadRequestException;
import com.example.marginsapi.dto.quote.CreateQuoteRequest;
import com.example.marginsapi.dto.quote.QuoteResponse;
import com.example.marginsapi.dto.quote.UpdateQuoteRequest;
import com.example.marginsapi.model.Book;
import com.example.marginsapi.model.Quote;
import com.example.marginsapi.model.User;
import com.example.marginsapi.repository.QuoteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuoteServiceTest {

    @Mock
    private QuoteRepository quoteRepository;

    @Mock
    private DomainLookupService domainLookupService;

    @InjectMocks
    private QuoteService quoteService;

    @Test
    void createQuote_savesQuote_whenRequestIsValid() {
        Long userId = 1L;
        Long bookId = 10L;
        User user = User.builder()
                .id(userId)
                .email("reader@example.com")
                .displayName("Reader")
                .passwordHash("hash")
                .roles(Set.of())
                .build();
        Book book = Book.builder().id(bookId).title("Book Title").build();
        CreateQuoteRequest request = new CreateQuoteRequest("  Great passage  ", 42, "  note  ");

        when(domainLookupService.getUser(userId)).thenReturn(user);
        when(domainLookupService.getBook(bookId)).thenReturn(book);
        when(quoteRepository.save(any(Quote.class))).thenAnswer(invocation -> {
            Quote quote = invocation.getArgument(0);
            quote.setId(99L);
            return quote;
        });

        QuoteResponse response = quoteService.createQuote(userId, bookId, request);

        assertThat(response.id()).isEqualTo(99L);
        assertThat(response.bookId()).isEqualTo(bookId);
        assertThat(response.userId()).isEqualTo(userId);
        assertThat(response.text()).isEqualTo("Great passage");
        assertThat(response.pageNumber()).isEqualTo(42);
        assertThat(response.note()).isEqualTo("note");

        verify(domainLookupService).getUser(userId);
        verify(domainLookupService).getBook(bookId);
        verify(quoteRepository).save(any(Quote.class));
    }

    @Test
    void createQuote_throwsBadRequest_whenTextIsBlank() {
        Long userId = 1L;
        Long bookId = 10L;

        assertThatThrownBy(() -> quoteService.createQuote(userId, bookId, new CreateQuoteRequest("   ", null, null)))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Quote text cannot be empty");

        verify(quoteRepository, never()).save(any());
    }

    @Test
    void updateQuote_updatesOnlyProvidedFields() {
        Long userId = 1L;
        Long quoteId = 7L;
        Quote quote = Quote.builder()
                .id(quoteId)
                .user(User.builder().id(userId).build())
                .book(Book.builder().id(10L).build())
                .text("Old text")
                .pageNumber(12)
                .note("Old note")
                .build();
        UpdateQuoteRequest request = new UpdateQuoteRequest(null, 18, "  New note  ");

        when(domainLookupService.getOwnedQuote(userId, quoteId)).thenReturn(quote);
        when(quoteRepository.save(quote)).thenReturn(quote);

        QuoteResponse response = quoteService.updateQuote(userId, quoteId, request);

        assertThat(quote.getText()).isEqualTo("Old text");
        assertThat(quote.getPageNumber()).isEqualTo(18);
        assertThat(quote.getNote()).isEqualTo("New note");
        assertThat(response.pageNumber()).isEqualTo(18);
        assertThat(response.note()).isEqualTo("New note");

        verify(domainLookupService).getOwnedQuote(userId, quoteId);
        verify(quoteRepository).save(quote);
    }

    @Test
    void deleteQuote_deletesOwnedQuote() {
        Long userId = 1L;
        Long quoteId = 7L;
        Quote quote = Quote.builder().id(quoteId).build();

        when(domainLookupService.getOwnedQuote(userId, quoteId)).thenReturn(quote);

        quoteService.deleteQuote(userId, quoteId);

        verify(domainLookupService).getOwnedQuote(userId, quoteId);
        verify(quoteRepository).delete(quote);
    }

    @Test
    void getBookQuotes_mapsPageToQuoteResponses() {
        Long bookId = 10L;
        Pageable pageable = PageRequest.of(0, 20);
        Quote quote = Quote.builder()
                .id(5L)
                .book(Book.builder().id(bookId).build())
                .user(User.builder().id(1L).build())
                .text("Quoted text")
                .pageNumber(33)
                .note("Note")
                .build();
        Page<Quote> quotes = new PageImpl<>(List.of(quote), pageable, 1);

        when(quoteRepository.findAllByBook_Id(bookId, pageable)).thenReturn(quotes);

        Page<QuoteResponse> result = quoteService.getBookQuotes(bookId, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).bookId()).isEqualTo(bookId);
        assertThat(result.getContent().get(0).text()).isEqualTo("Quoted text");

        verify(quoteRepository).findAllByBook_Id(bookId, pageable);
        verifyNoInteractions(domainLookupService);
    }

    @Test
    void getMyQuotes_mapsPageToQuoteResponses() {
        Long userId = 1L;
        Pageable pageable = PageRequest.of(0, 20);
        Quote quote = Quote.builder()
                .id(5L)
                .book(Book.builder().id(10L).build())
                .user(User.builder().id(userId).build())
                .text("Quoted text")
                .pageNumber(33)
                .note("Note")
                .build();
        Page<Quote> quotes = new PageImpl<>(List.of(quote), pageable, 1);

        when(quoteRepository.findAllByUser_Id(userId, pageable)).thenReturn(quotes);

        Page<QuoteResponse> result = quoteService.getMyQuotes(userId, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).userId()).isEqualTo(userId);

        verify(quoteRepository).findAllByUser_Id(userId, pageable);
        verifyNoInteractions(domainLookupService);
    }
}
