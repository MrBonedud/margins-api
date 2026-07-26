package com.example.marginsapi.service;

import com.example.marginsapi.common.exception.NotFoundException;
import com.example.marginsapi.dto.book.BookResponse;
import com.example.marginsapi.dto.book.BookSummaryResponse;
import com.example.marginsapi.dto.book.GoogleBooksImageLinks;
import com.example.marginsapi.dto.book.GoogleBooksSearchResponse;
import com.example.marginsapi.dto.book.GoogleBooksVolumeInfo;
import com.example.marginsapi.dto.book.GoogleBooksVolumeItem;
import com.example.marginsapi.dto.review.ReviewResponse;
import com.example.marginsapi.model.Book;
import com.example.marginsapi.model.Review;
import com.example.marginsapi.model.Shelf;
import com.example.marginsapi.repository.BookRepository;
import com.example.marginsapi.repository.QuoteRepository;
import com.example.marginsapi.repository.ReviewRepository;
import com.example.marginsapi.repository.ShelfRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class BookService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(BookService.class);
    private final BookRepository bookRepository;
    private final ReviewRepository reviewRepository;
    private final QuoteRepository quoteRepository;
    private final ShelfRepository shelfRepository;
    private final GoogleBooksClient googleBooksClient;

    @Transactional(readOnly = true)
    public Page<BookSummaryResponse> searchBooks(String query, Pageable pageable) {
        try {
            GoogleBooksSearchResponse response = googleBooksClient.searchBooks(query, pageable);
            List<BookSummaryResponse> content = Optional.ofNullable(response.items())
                    .orElse(List.of())
                    .stream()
                    .map(this::toSummaryResponse)
                    .toList();

            long total = response.totalItems() == null ? content.size() : response.totalItems().longValue();
            return new PageImpl<>(content, pageable, total);
        } catch (RestClientException ex) {
            log.warn("Google Books API call failed for query '{}', falling back to stored books", query, ex);
            return searchStoredBooks(query, pageable);
        }
    }

    @Transactional(readOnly = true)
    public Page<BookSummaryResponse> searchStoredBooks(String query, Pageable pageable) {
        return bookRepository.searchStoredBooks(query, pageable).map(this::toSummaryResponse);
    }

    @Transactional
    public BookResponse getOrCreateBook(String googleBooksId) {
        // First interaction should persist the book locally so shelves and reviews can reference a stable record.
        Book book = bookRepository.findByGoogleBooksId(googleBooksId)
                .orElseGet(() -> bookRepository.save(toEntity(googleBooksClient.fetchVolume(googleBooksId))));
        return toResponse(book, null);
    }

    @Transactional(readOnly = true)
    public BookResponse getBookById(Long id) {
        return getBookById(id, null);
    }

    @Transactional(readOnly = true)
    public BookResponse getBookById(Long id, Long userId) {
        Book book = bookRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Book not found"));
        return toResponse(book, userId);
    }

    private Book toEntity(GoogleBooksVolumeItem item) {
        if (item == null || item.volumeInfo() == null) {
            throw new NotFoundException("Book not found");
        }

        GoogleBooksVolumeInfo volumeInfo = item.volumeInfo();
        GoogleBooksImageLinks imageLinks = volumeInfo.imageLinks();

        return Book.builder()
                .googleBooksId(item.id())
                .title(volumeInfo.title())
                .subtitle(volumeInfo.subtitle())
                .description(volumeInfo.description())
                .thumbnailUrl(imageLinks == null ? null : imageLinks.thumbnail())
                .smallThumbnailUrl(imageLinks == null ? null : imageLinks.smallThumbnail())
                .authors(toSet(volumeInfo.authors()))
                .categories(toSet(volumeInfo.categories()))
                .publisher(volumeInfo.publisher())
                .publishedDate(volumeInfo.publishedDate())
                .pageCount(volumeInfo.pageCount())
                .language(volumeInfo.language())
                .infoLink(volumeInfo.infoLink())
                .averageRating(volumeInfo.averageRating())
                .ratingsCount(volumeInfo.ratingsCount())
                .build();
    }

    private BookSummaryResponse toSummaryResponse(GoogleBooksVolumeItem item) {
        GoogleBooksVolumeInfo volumeInfo = item.volumeInfo();
        GoogleBooksImageLinks imageLinks = volumeInfo == null ? null : volumeInfo.imageLinks();

        return new BookSummaryResponse(
                item.id(),
                volumeInfo == null ? null : volumeInfo.title(),
                volumeInfo == null ? null : volumeInfo.subtitle(),
                volumeInfo == null ? List.of() : Optional.ofNullable(volumeInfo.authors()).orElse(List.of()),
                imageLinks == null ? null : imageLinks.thumbnail(),
                volumeInfo == null ? null : volumeInfo.publishedDate(),
                volumeInfo == null ? null : volumeInfo.averageRating(),
                volumeInfo == null ? null : volumeInfo.ratingsCount()
        );
    }

    private BookSummaryResponse toSummaryResponse(Book book) {
        return new BookSummaryResponse(
                book.getGoogleBooksId(),
                book.getTitle(),
                book.getSubtitle(),
                List.copyOf(book.getAuthors()),
                book.getThumbnailUrl(),
                book.getPublishedDate(),
                book.getAverageRating(),
                book.getRatingsCount()
        );
    }

    private BookResponse toResponse(Book book, Long userId) {
        ReviewResponse myReview = null;
        List<Long> shelfIds = List.of();

        if (userId != null) {
            myReview = reviewRepository.findByBook_IdAndUser_Id(book.getId(), userId)
                    .map(this::toReviewResponse)
                    .orElse(null);
            shelfIds = shelfRepository.findAllByOwner_IdAndBooks_IdOrderByNameAsc(userId, book.getId())
                    .stream()
                    .map(Shelf::getId)
                    .toList();
        }

        return new BookResponse(
                book.getId(),
                book.getGoogleBooksId(),
                book.getTitle(),
                book.getSubtitle(),
                book.getDescription(),
                book.getThumbnailUrl(),
                book.getSmallThumbnailUrl(),
                List.copyOf(book.getAuthors()),
                List.copyOf(book.getCategories()),
                book.getPublisher(),
                book.getPublishedDate(),
                book.getPageCount(),
                book.getLanguage(),
                book.getInfoLink(),
                book.getAverageRating(),
                book.getRatingsCount(),
                reviewRepository.countByBook_Id(book.getId()),
                quoteRepository.countByBook_Id(book.getId()),
                myReview,
                shelfIds
        );
    }

    private ReviewResponse toReviewResponse(Review review) {
        return new ReviewResponse(
                review.getId(),
                review.getBook().getId(),
                review.getUser().getId(),
                review.getRating(),
                review.isSpoiler(),
                review.getBody(),
                review.getCreatedAt(),
                review.getUpdatedAt()
        );
    }

    private Set<String> toSet(List<String> values) {
        return Optional.ofNullable(values)
                .orElse(List.of())
                .stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .collect(java.util.stream.Collectors.toCollection(java.util.LinkedHashSet::new));
    }
}
