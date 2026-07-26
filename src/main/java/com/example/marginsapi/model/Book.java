package com.example.marginsapi.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "books", uniqueConstraints = {
        @UniqueConstraint(name = "uk_books_google_books_id", columnNames = "google_books_id")
})
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "google_books_id", nullable = false, length = 64)
    private String googleBooksId;

    @Column(nullable = false, length = 500)
    private String title;

    @Column(length = 500)
    private String subtitle;

    @Column(length = 2000)
    private String description;

    @Column(length = 1000)
    private String thumbnailUrl;

    @Column(length = 500)
    private String smallThumbnailUrl;

    @Column(length = 255)
    private String publisher;

    @Column(length = 32)
    private String publishedDate;

    private Integer pageCount;

    @Column(length = 16)
    private String language;

    @Column(length = 1000)
    private String infoLink;

    private Double averageRating;

    private Integer ratingsCount;

    @Builder.Default
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "book_authors", joinColumns = @JoinColumn(name = "book_id"))
    @Column(name = "author", nullable = false, length = 255)
    private Set<String> authors = new LinkedHashSet<>();

    @Builder.Default
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "book_categories", joinColumns = @JoinColumn(name = "book_id"))
    @Column(name = "category", nullable = false, length = 255)
    private Set<String> categories = new LinkedHashSet<>();

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    public void touchCreateAudit() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    public void touchUpdateAudit() {
        updatedAt = Instant.now();
    }

    @PrePersist
    void onCreate() {
        touchCreateAudit();
    }

    @PreUpdate
    void onUpdate() {
        touchUpdateAudit();
    }
}
