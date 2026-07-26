package com.example.marginsapi.repository;

import com.example.marginsapi.model.Shelf;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ShelfRepository extends JpaRepository<Shelf, Long> {

    Page<Shelf> findAllByOwner_Id(Long ownerId, Pageable pageable);

    boolean existsByOwner_IdAndNameIgnoreCase(Long ownerId, String name);

    Optional<Shelf> findByIdAndOwner_Id(Long id, Long ownerId);

    List<Shelf> findAllByOwner_IdAndBooks_IdOrderByNameAsc(Long ownerId, Long bookId);
}
