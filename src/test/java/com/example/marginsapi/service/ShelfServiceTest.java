package com.example.marginsapi.service;

import com.example.marginsapi.common.exception.ConflictException;
import com.example.marginsapi.common.exception.NotFoundException;
import com.example.marginsapi.dto.shelf.CreateShelfRequest;
import com.example.marginsapi.dto.shelf.ShelfResponse;
import com.example.marginsapi.model.Book;
import com.example.marginsapi.model.Shelf;
import com.example.marginsapi.model.User;
import com.example.marginsapi.repository.ShelfRepository;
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
class ShelfServiceTest {

    @Mock
    private ShelfRepository shelfRepository;

    @Mock
    private DomainLookupService domainLookupService;

    @InjectMocks
    private ShelfService shelfService;

    @Test
    void createShelf_savesShelf_whenNameIsUnique() {
        Long userId = 1L;
        User owner = User.builder()
                .id(userId)
                .email("reader@example.com")
                .displayName("Reader")
                .passwordHash("hash")
                .roles(Set.of())
                .build();

        CreateShelfRequest request = new CreateShelfRequest("  Sci-Fi  ", "  Favorite space books  ", true);

        when(domainLookupService.getUser(userId)).thenReturn(owner);
        when(shelfRepository.existsByOwner_IdAndNameIgnoreCase(userId, "Sci-Fi")).thenReturn(false);
        when(shelfRepository.save(any(Shelf.class))).thenAnswer(invocation -> {
            Shelf shelf = invocation.getArgument(0);
            shelf.setId(10L);
            return shelf;
        });

        ShelfResponse response = shelfService.createShelf(userId, request);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.name()).isEqualTo("Sci-Fi");
        assertThat(response.description()).isEqualTo("Favorite space books");
        assertThat(response.publicShelf()).isTrue();
        assertThat(response.defaultShelf()).isFalse();

        verify(domainLookupService).getUser(userId);
        verify(shelfRepository).existsByOwner_IdAndNameIgnoreCase(userId, "Sci-Fi");
        verify(shelfRepository).save(any(Shelf.class));
    }

    @Test
    void createShelf_throwsConflict_whenNameAlreadyExists() {
        Long userId = 1L;

        CreateShelfRequest request = new CreateShelfRequest("Sci-Fi", null, false);

        when(shelfRepository.existsByOwner_IdAndNameIgnoreCase(userId, "Sci-Fi")).thenReturn(true);

        assertThatThrownBy(() -> shelfService.createShelf(userId, request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Shelf name already exists");

        verify(shelfRepository).existsByOwner_IdAndNameIgnoreCase(userId, "Sci-Fi");
        verify(shelfRepository, never()).save(any());
        verifyNoInteractions(domainLookupService);
    }

    @Test
    void createDefaultShelves_savesThreeBuiltInShelves_whenMissing() {
        Long userId = 1L;
        User owner = User.builder()
                .id(userId)
                .email("reader@example.com")
                .displayName("Reader")
                .passwordHash("hash")
                .roles(Set.of())
                .build();

        when(shelfRepository.existsByOwner_IdAndNameIgnoreCase(userId, "Want to Read")).thenReturn(false);
        when(shelfRepository.existsByOwner_IdAndNameIgnoreCase(userId, "Reading")).thenReturn(false);
        when(shelfRepository.existsByOwner_IdAndNameIgnoreCase(userId, "Finished")).thenReturn(false);

        shelfService.createDefaultShelves(owner);

        verify(shelfRepository).existsByOwner_IdAndNameIgnoreCase(userId, "Want to Read");
        verify(shelfRepository).existsByOwner_IdAndNameIgnoreCase(userId, "Reading");
        verify(shelfRepository).existsByOwner_IdAndNameIgnoreCase(userId, "Finished");
        verify(shelfRepository, org.mockito.Mockito.times(3)).save(any(Shelf.class));
    }

    @Test
    void getMyShelves_mapsPageToShelfResponses() {
        Long userId = 1L;
        Pageable pageable = PageRequest.of(0, 20);
        User owner = User.builder()
                .id(userId)
                .email("reader@example.com")
                .displayName("Reader")
                .passwordHash("hash")
                .roles(Set.of())
                .build();
        Shelf shelf = Shelf.builder()
                .id(7L)
                .owner(owner)
                .name("Reading")
                .description("Current reads")
                .publicShelf(false)
                .defaultShelf(false)
                .build();

        Page<Shelf> shelves = new PageImpl<>(List.of(shelf), pageable, 1);
        when(shelfRepository.findAllByOwner_Id(userId, pageable)).thenReturn(shelves);

        Page<ShelfResponse> result = shelfService.getMyShelves(userId, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).name()).isEqualTo("Reading");
        assertThat(result.getContent().get(0).description()).isEqualTo("Current reads");
        assertThat(result.getContent().get(0).publicShelf()).isFalse();

        verify(shelfRepository).findAllByOwner_Id(userId, pageable);
        verifyNoInteractions(domainLookupService);
    }

    @Test
    void addBookToShelf_addsBook_whenShelfBelongsToUser() {
        Long userId = 1L;
        Long shelfId = 7L;
        Long bookId = 15L;

        Shelf shelf = Shelf.builder()
                .id(shelfId)
                .owner(User.builder().id(userId).build())
                .name("Reading")
                .build();
        Book book = Book.builder()
                .id(bookId)
                .googleBooksId("google-15")
                .title("Book Title")
                .build();

        when(domainLookupService.getOwnedShelf(userId, shelfId)).thenReturn(shelf);
        when(domainLookupService.getBook(bookId)).thenReturn(book);

        shelfService.addBookToShelf(userId, shelfId, bookId);

        assertThat(shelf.getBooks()).hasSize(1);
        assertThat(shelf.getBooks()).contains(book);
        verify(domainLookupService).getOwnedShelf(userId, shelfId);
        verify(domainLookupService).getBook(bookId);
    }

    @Test
    void removeBookFromShelf_removesBook_whenBookIsOnShelf() {
        Long userId = 1L;
        Long shelfId = 7L;
        Long bookId = 15L;

        Book book = Book.builder()
                .id(bookId)
                .googleBooksId("google-15")
                .title("Book Title")
                .build();
        Shelf shelf = Shelf.builder()
                .id(shelfId)
                .owner(User.builder().id(userId).build())
                .name("Reading")
                .books(new java.util.LinkedHashSet<>(Set.of(book)))
                .build();

        when(domainLookupService.getOwnedShelf(userId, shelfId)).thenReturn(shelf);

        shelfService.removeBookFromShelf(userId, shelfId, bookId);

        assertThat(shelf.getBooks()).isEmpty();
        verify(domainLookupService).getOwnedShelf(userId, shelfId);
    }

    @Test
    void addBookToShelf_throwsNotFound_whenShelfDoesNotBelongToUser() {
        Long userId = 1L;
        Long shelfId = 7L;
        Long bookId = 15L;

        when(domainLookupService.getOwnedShelf(userId, shelfId)).thenThrow(new NotFoundException("Shelf not found"));

        assertThatThrownBy(() -> shelfService.addBookToShelf(userId, shelfId, bookId))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Shelf not found");

        verify(domainLookupService).getOwnedShelf(userId, shelfId);
        verifyNoInteractions(shelfRepository);
    }
}
