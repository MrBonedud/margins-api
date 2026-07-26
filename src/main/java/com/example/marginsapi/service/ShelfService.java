package com.example.marginsapi.service;

import com.example.marginsapi.common.exception.ConflictException;
import com.example.marginsapi.dto.shelf.CreateShelfRequest;
import com.example.marginsapi.dto.shelf.ShelfResponse;
import com.example.marginsapi.model.Shelf;
import com.example.marginsapi.model.User;
import com.example.marginsapi.repository.ShelfRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ShelfService {

    private static final String WANT_TO_READ = "Want to Read";
    private static final String READING = "Reading";
    private static final String FINISHED = "Finished";

    private final ShelfRepository shelfRepository;
    private final DomainLookupService domainLookupService;

    @Transactional
    public ShelfResponse createShelf(Long userId, CreateShelfRequest request) {
        String name = request.name().trim();
        String description = request.description() == null ? null : request.description().trim();

        if (shelfRepository.existsByOwner_IdAndNameIgnoreCase(userId, name)) {
            throw new ConflictException("Shelf name already exists");
        }

        User owner = domainLookupService.getUser(userId);
        Shelf shelf = Shelf.builder()
                .owner(owner)
                .name(name)
                .description(description)
                .publicShelf(request.publicShelf())
                .defaultShelf(false)
                .build();

        shelf = shelfRepository.save(shelf);
        return toResponse(shelf);
    }

    @Transactional
    public void createDefaultShelves(User owner) {
        List.of(WANT_TO_READ, READING, FINISHED)
                .forEach(name -> createDefaultShelfIfMissing(owner, name));
    }

    @Transactional(readOnly = true)
    public Page<ShelfResponse> getMyShelves(Long userId, Pageable pageable) {
        return shelfRepository.findAllByOwner_Id(userId, pageable)
                .map(this::toResponse);
    }

    @Transactional
    public void addBookToShelf(Long userId, Long shelfId, Long bookId) {
        Shelf shelf = domainLookupService.getOwnedShelf(userId, shelfId);
        var book = domainLookupService.getBook(bookId);

        boolean alreadyOnShelf = shelf.getBooks().stream()
                .anyMatch(existing -> existing.getId().equals(book.getId()));
        if (!alreadyOnShelf) {
            shelf.getBooks().add(book);
        }
    }

    @Transactional
    public void removeBookFromShelf(Long userId, Long shelfId, Long bookId) {
        Shelf shelf = domainLookupService.getOwnedShelf(userId, shelfId);
        boolean removed = shelf.getBooks().removeIf(existing -> existing.getId().equals(bookId));
        if (!removed) {
            throw new ConflictException("Book is not on this shelf");
        }
    }

    private ShelfResponse toResponse(Shelf shelf) {
        return new ShelfResponse(
                shelf.getId(),
                shelf.getName(),
                shelf.getDescription(),
                shelf.isPublicShelf(),
                shelf.isDefaultShelf(),
                shelf.getCreatedAt(),
                shelf.getUpdatedAt()
        );
    }

    private void createDefaultShelfIfMissing(User owner, String name) {
        if (shelfRepository.existsByOwner_IdAndNameIgnoreCase(owner.getId(), name)) {
            return;
        }

        Shelf shelf = Shelf.builder()
                .owner(owner)
                .name(name)
                .description(null)
                .publicShelf(false)
                .defaultShelf(true)
                .build();
        shelfRepository.save(shelf);
    }
}
