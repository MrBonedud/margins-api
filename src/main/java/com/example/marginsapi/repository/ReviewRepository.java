package com.example.marginsapi.repository;

import com.example.marginsapi.model.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    // TODO: Use this to prevent duplicate reviews for the same book by the same user.
    Optional<Review> findByBook_IdAndUser_Id(Long bookId, Long userId);

    // TODO: Use this when loading a specific review to make sure the current user owns it.
    Optional<Review> findByIdAndUser_Id(Long reviewId, Long userId);

    // TODO: Use this to list reviews for a book page.
    Page<Review> findAllByBook_Id(Long bookId, Pageable pageable);

    // TODO: Use this to list the current user's reviews.
    Page<Review> findAllByUser_Id(Long userId, Pageable pageable);

    long countByBook_Id(Long bookId);
}
