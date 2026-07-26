package com.example.marginsapi.service;

import com.example.marginsapi.common.exception.ConflictException;
import com.example.marginsapi.dto.review.CreateReviewRequest;
import com.example.marginsapi.dto.review.ReviewResponse;
import com.example.marginsapi.dto.review.UpdateReviewRequest;
import com.example.marginsapi.model.Book;
import com.example.marginsapi.model.Review;
import com.example.marginsapi.model.User;
import com.example.marginsapi.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final DomainLookupService domainLookupService;

    private ReviewResponse toResponse(Review review) {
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


    public ReviewResponse createReview(Long userId, Long bookId, CreateReviewRequest request) {


        if (reviewRepository.findByBook_IdAndUser_Id(bookId, userId).isPresent()) {
            throw new ConflictException("Review already exists");
        }

        User owner = domainLookupService.getUser(userId);

        Book book = domainLookupService.getBook(bookId);

        String body = request.body() == null || request.body().isBlank()
                ? null
                : request.body().trim();

        Review review = Review.builder()
                .user(owner)
                .book(book)
                .rating(request.rating())
                .spoiler(request.spoiler())
                .body(body)
                .build();

        review = reviewRepository.save(review);
        return toResponse(review);
    }

    public ReviewResponse updateReview(Long userId, Long reviewId, UpdateReviewRequest request) {
        Review review = domainLookupService.getOwnedReview(userId, reviewId);

        if (request.rating() != null) {
            review.setRating(request.rating());
        }

        if (request.spoiler() != null) {
            review.setSpoiler(request.spoiler());
        }

        if (request.body() != null) {
            review.setBody(request.body().isBlank() ? null : request.body().trim());
        }

        review = reviewRepository.save(review);
        return toResponse(review);
    }

    public void deleteReview(Long userId, Long reviewId) {

        Review review = domainLookupService.getOwnedReview(userId, reviewId);

        reviewRepository.delete(review);
    }

    public Page<ReviewResponse> getBookReviews(Long bookId, Pageable pageable) {
        return reviewRepository.findAllByBook_Id(bookId, pageable)
                .map(this::toResponse);
    }

    public Page<ReviewResponse> getMyReviews(Long userId, Pageable pageable) {
        return reviewRepository.findAllByUser_Id(userId, pageable)
                .map(this::toResponse);
    }
}
