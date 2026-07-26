package com.example.marginsapi.repository;

import com.example.marginsapi.model.Quote;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QuoteRepository extends JpaRepository<Quote, Long> {

    Optional<Quote> findByIdAndUser_Id(Long quoteId, Long userId);

    Page<Quote> findAllByBook_Id(Long bookId, Pageable pageable);

    Page<Quote> findAllByUser_Id(Long userId, Pageable pageable);

    long countByBook_Id(Long bookId);
}
