package com.example.marginsapi.service;

import com.example.marginsapi.dto.book.BookResponse;
import com.example.marginsapi.dto.book.BookSummaryResponse;
import com.example.marginsapi.dto.book.GoogleBooksImageLinks;
import com.example.marginsapi.dto.book.GoogleBooksSearchResponse;
import com.example.marginsapi.dto.book.GoogleBooksVolumeInfo;
import com.example.marginsapi.dto.book.GoogleBooksVolumeItem;
import com.example.marginsapi.dto.review.ReviewResponse;
import com.example.marginsapi.model.Book;
import com.example.marginsapi.repository.BookRepository;
import com.example.marginsapi.repository.QuoteRepository;
import com.example.marginsapi.repository.ReviewRepository;
import com.example.marginsapi.repository.ShelfRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private QuoteRepository quoteRepository;

    @Mock
    private ShelfRepository shelfRepository;

    @Mock
    private GoogleBooksClient googleBooksClient;

    @InjectMocks
    private BookService bookService;

    @Test
    void getOrCreateBook_returnsExistingBook_whenBookAlreadyExists() {
        // arrange
        String googleBooksId = "existing-id";
        Book existingBook = Book.builder()
                .id(1L)
                .googleBooksId(googleBooksId)
                .title("Existing Title")
                .subtitle("Existing Subtitle")
                .description("Existing Description")
                .thumbnailUrl("thumb")
                .smallThumbnailUrl("small-thumb")
                .authors(Set.of("Author One"))
                .categories(Set.of("Fiction"))
                .publisher("Publisher")
                .publishedDate("2024-01-01")
                .pageCount(123)
                .language("en")
                .infoLink("https://example.com")
                .averageRating(4.5)
                .ratingsCount(42)
                .build();

        when(bookRepository.findByGoogleBooksId(googleBooksId)).thenReturn(Optional.of(existingBook));

        // act
        BookResponse response = bookService.getOrCreateBook(googleBooksId);

        // assert
        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.googleBooksId()).isEqualTo(googleBooksId);
        assertThat(response.title()).isEqualTo("Existing Title");
        assertThat(response.authors()).containsExactly("Author One");
        assertThat(response.reviewCount()).isZero();
        assertThat(response.quoteCount()).isZero();
        assertThat(response.myReview()).isNull();
        assertThat(response.shelfIds()).isEmpty();

        verify(bookRepository).findByGoogleBooksId(googleBooksId);
        verifyNoInteractions(googleBooksClient);
        verify(bookRepository, never()).save(any());
    }

    @Test
    void getOrCreateBook_savesBook_whenBookDoesNotExist() {
        // arrange
        String googleBooksId = "new-id";
        Pageable pageable = PageRequest.of(0, 20);

        GoogleBooksVolumeItem volumeItem = new GoogleBooksVolumeItem(
                googleBooksId,
                new GoogleBooksVolumeInfo(
                        "New Title",
                        "New Subtitle",
                        "New Description",
                        List.of("Author One", "Author Two"),
                        List.of("Fiction", "Fantasy"),
                        "Publisher",
                        "2024-01-01",
                        321,
                        "en",
                        "https://example.com",
                        4.8,
                        99,
                        new GoogleBooksImageLinks("thumb", "small-thumb")
                )
        );

        when(bookRepository.findByGoogleBooksId(googleBooksId)).thenReturn(Optional.empty());
        when(googleBooksClient.fetchVolume(googleBooksId)).thenReturn(volumeItem);
        when(bookRepository.save(any(Book.class))).thenAnswer(invocation -> {
            Book saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        // act
        BookResponse response = bookService.getOrCreateBook(googleBooksId);

        // assert
        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.googleBooksId()).isEqualTo(googleBooksId);
        assertThat(response.title()).isEqualTo("New Title");
        assertThat(response.authors()).containsExactly("Author One", "Author Two");
        assertThat(response.categories()).containsExactly("Fiction", "Fantasy");
        assertThat(response.reviewCount()).isZero();
        assertThat(response.quoteCount()).isZero();
        assertThat(response.myReview()).isNull();
        assertThat(response.shelfIds()).isEmpty();

        verify(bookRepository).findByGoogleBooksId(googleBooksId);
        verify(googleBooksClient).fetchVolume(googleBooksId);
        verify(bookRepository).save(any(Book.class));
    }

    @Test
    void getBookById_includesReviewAndQuoteCounts() {
        Book book = Book.builder()
                .id(7L)
                .googleBooksId("book-7")
                .title("Detail Title")
                .authors(Set.of("Author"))
                .categories(Set.of("Fiction"))
                .build();
        ReviewResponse myReview = new ReviewResponse(11L, 7L, 1L, 4, false, "Nice", null, null);

        when(bookRepository.findById(7L)).thenReturn(Optional.of(book));
        when(reviewRepository.findByBook_IdAndUser_Id(7L, 1L)).thenReturn(Optional.empty());
        when(reviewRepository.countByBook_Id(7L)).thenReturn(3L);
        when(quoteRepository.countByBook_Id(7L)).thenReturn(5L);
        when(shelfRepository.findAllByOwner_IdAndBooks_IdOrderByNameAsc(1L, 7L)).thenReturn(List.of());

        BookResponse response = bookService.getBookById(7L, 1L);

        assertThat(response.id()).isEqualTo(7L);
        assertThat(response.reviewCount()).isEqualTo(3L);
        assertThat(response.quoteCount()).isEqualTo(5L);
        assertThat(response.myReview()).isNull();
        assertThat(response.shelfIds()).isEmpty();
    }

    @Test
    void getBookById_includesUserSpecificState_whenUserIdIsProvided() {
        Book book = Book.builder()
                .id(7L)
                .googleBooksId("book-7")
                .title("Detail Title")
                .authors(Set.of("Author"))
                .categories(Set.of("Fiction"))
                .build();
        ReviewResponse myReview = new ReviewResponse(11L, 7L, 1L, 4, false, "Nice", null, null);
        com.example.marginsapi.model.Review review = com.example.marginsapi.model.Review.builder()
                .id(11L)
                .book(book)
                .user(com.example.marginsapi.model.User.builder().id(1L).build())
                .rating(4)
                .spoiler(false)
                .body("Nice")
                .build();
        com.example.marginsapi.model.Shelf shelf = com.example.marginsapi.model.Shelf.builder()
                .id(21L)
                .owner(com.example.marginsapi.model.User.builder().id(1L).build())
                .name("Reading")
                .build();

        when(bookRepository.findById(7L)).thenReturn(Optional.of(book));
        when(reviewRepository.findByBook_IdAndUser_Id(7L, 1L)).thenReturn(Optional.of(review));
        when(reviewRepository.countByBook_Id(7L)).thenReturn(3L);
        when(quoteRepository.countByBook_Id(7L)).thenReturn(5L);
        when(shelfRepository.findAllByOwner_IdAndBooks_IdOrderByNameAsc(1L, 7L)).thenReturn(List.of(shelf));

        BookResponse response = bookService.getBookById(7L, 1L);

        assertThat(response.myReview()).isEqualTo(myReview);
        assertThat(response.shelfIds()).containsExactly(21L);
        assertThat(response.reviewCount()).isEqualTo(3L);
        assertThat(response.quoteCount()).isEqualTo(5L);
    }

    @Test
    void searchBooks_mapsGoogleBooksResultsToPage() {
        // arrange
        Pageable pageable = PageRequest.of(0, 20);
        GoogleBooksSearchResponse searchResponse = new GoogleBooksSearchResponse(
                2,
                List.of(
                        new GoogleBooksVolumeItem(
                                "book-1",
                                new GoogleBooksVolumeInfo(
                                        "Title 1",
                                        null,
                                        null,
                                        List.of("Author 1"),
                                        List.of(),
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null
                                )
                        ),
                        new GoogleBooksVolumeItem(
                                "book-2",
                                new GoogleBooksVolumeInfo(
                                        "Title 2",
                                        "Subtitle 2",
                                        null,
                                        List.of("Author 2"),
                                        List.of(),
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null
                                )
                        )
                )
        );

        when(googleBooksClient.searchBooks("spring boot", pageable)).thenReturn(searchResponse);

        // act
        Page<BookSummaryResponse> result = bookService.searchBooks("spring boot", pageable);

        // assert
        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent().get(0).googleBooksId()).isEqualTo("book-1");
        assertThat(result.getContent().get(0).title()).isEqualTo("Title 1");
        assertThat(result.getContent().get(1).subtitle()).isEqualTo("Subtitle 2");

        verify(googleBooksClient).searchBooks("spring boot", pageable);
    }
}
