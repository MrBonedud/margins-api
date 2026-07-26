package com.example.marginsapi.service;

import com.example.marginsapi.common.exception.ConflictException;
import com.example.marginsapi.dto.review.CreateReviewRequest;
import com.example.marginsapi.dto.review.ReviewResponse;
import com.example.marginsapi.dto.review.UpdateReviewRequest;
import com.example.marginsapi.model.Book;
import com.example.marginsapi.model.Review;
import com.example.marginsapi.model.User;
import com.example.marginsapi.repository.ReviewRepository;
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
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private DomainLookupService domainLookupService;

    @InjectMocks
    private ReviewService reviewService;

    @Test
    void createReview_savesReview_whenBookHasNoExistingReviewFromUser() {
        Long userId = 1L;
        Long bookId = 10L;
        User user = User.builder().id(userId).email("reader@example.com").displayName("Reader").passwordHash("hash").roles(Set.of()).build();
        Book book = Book.builder().id(bookId).title("Book Title").build();
        CreateReviewRequest request = new CreateReviewRequest(5, true, "  Great book  ");

        when(reviewRepository.findByBook_IdAndUser_Id(bookId, userId)).thenReturn(Optional.empty());
        when(domainLookupService.getUser(userId)).thenReturn(user);
        when(domainLookupService.getBook(bookId)).thenReturn(book);
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> {
            Review review = invocation.getArgument(0);
            review.setId(99L);
            return review;
        });

        ReviewResponse response = reviewService.createReview(userId, bookId, request);

        assertThat(response.id()).isEqualTo(99L);
        assertThat(response.bookId()).isEqualTo(bookId);
        assertThat(response.userId()).isEqualTo(userId);
        assertThat(response.rating()).isEqualTo(5);
        assertThat(response.spoiler()).isTrue();
        assertThat(response.body()).isEqualTo("Great book");

        verify(reviewRepository).findByBook_IdAndUser_Id(bookId, userId);
        verify(domainLookupService).getUser(userId);
        verify(domainLookupService).getBook(bookId);
        verify(reviewRepository).save(any(Review.class));
    }

    @Test
    void createReview_throwsConflict_whenReviewAlreadyExists() {
        Long userId = 1L;
        Long bookId = 10L;

        when(reviewRepository.findByBook_IdAndUser_Id(bookId, userId)).thenReturn(Optional.of(Review.builder().id(1L).build()));

        assertThatThrownBy(() -> reviewService.createReview(userId, bookId, new CreateReviewRequest(4, false, null)))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Review already exists");

        verify(reviewRepository).findByBook_IdAndUser_Id(bookId, userId);
        verifyNoInteractions(domainLookupService);
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void updateReview_updatesOnlyProvidedFields() {
        Long userId = 1L;
        Long reviewId = 7L;
        Review review = Review.builder()
                .id(reviewId)
                .user(User.builder().id(userId).build())
                .book(Book.builder().id(10L).build())
                .rating(3)
                .spoiler(false)
                .body("Old body")
                .build();
        UpdateReviewRequest request = new UpdateReviewRequest(null, true, "  New body  ");

        when(domainLookupService.getOwnedReview(userId, reviewId)).thenReturn(review);
        when(reviewRepository.save(review)).thenReturn(review);

        ReviewResponse response = reviewService.updateReview(userId, reviewId, request);

        assertThat(review.getRating()).isEqualTo(3);
        assertThat(review.isSpoiler()).isTrue();
        assertThat(review.getBody()).isEqualTo("New body");
        assertThat(response.spoiler()).isTrue();
        assertThat(response.body()).isEqualTo("New body");

        verify(domainLookupService).getOwnedReview(userId, reviewId);
        verify(reviewRepository).save(review);
    }

    @Test
    void deleteReview_deletesOwnedReview() {
        Long userId = 1L;
        Long reviewId = 7L;
        Review review = Review.builder().id(reviewId).build();

        when(domainLookupService.getOwnedReview(userId, reviewId)).thenReturn(review);

        reviewService.deleteReview(userId, reviewId);

        verify(domainLookupService).getOwnedReview(userId, reviewId);
        verify(reviewRepository).delete(review);
    }

    @Test
    void getBookReviews_mapsPageToReviewResponses() {
        Long bookId = 10L;
        Pageable pageable = PageRequest.of(0, 20);
        Review review = Review.builder()
                .id(5L)
                .book(Book.builder().id(bookId).build())
                .user(User.builder().id(1L).build())
                .rating(4)
                .spoiler(false)
                .body("Useful review")
                .build();
        Page<Review> reviews = new PageImpl<>(List.of(review), pageable, 1);

        when(reviewRepository.findAllByBook_Id(bookId, pageable)).thenReturn(reviews);

        Page<ReviewResponse> result = reviewService.getBookReviews(bookId, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).bookId()).isEqualTo(bookId);
        assertThat(result.getContent().get(0).body()).isEqualTo("Useful review");

        verify(reviewRepository).findAllByBook_Id(bookId, pageable);
        verifyNoInteractions(domainLookupService);
    }

    @Test
    void getMyReviews_mapsPageToReviewResponses() {
        Long userId = 1L;
        Pageable pageable = PageRequest.of(0, 20);
        Review review = Review.builder()
                .id(5L)
                .book(Book.builder().id(10L).build())
                .user(User.builder().id(userId).build())
                .rating(4)
                .spoiler(false)
                .body("Useful review")
                .build();
        Page<Review> reviews = new PageImpl<>(List.of(review), pageable, 1);

        when(reviewRepository.findAllByUser_Id(userId, pageable)).thenReturn(reviews);

        Page<ReviewResponse> result = reviewService.getMyReviews(userId, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).userId()).isEqualTo(userId);

        verify(reviewRepository).findAllByUser_Id(userId, pageable);
        verifyNoInteractions(domainLookupService);
    }
}
