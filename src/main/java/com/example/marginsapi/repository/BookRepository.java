package com.example.marginsapi.repository;

import com.example.marginsapi.model.Book;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, Long> {

    Optional<Book> findByGoogleBooksId(String googleBooksId);

    @Query(
            value = """
                    select distinct b
                    from Book b
                    left join b.authors a
                    where lower(b.title) like lower(concat('%', :query, '%'))
                       or lower(coalesce(b.subtitle, '')) like lower(concat('%', :query, '%'))
                       or lower(coalesce(a, '')) like lower(concat('%', :query, '%'))
                    order by b.title asc
                    """,
            countQuery = """
                    select count(distinct b)
                    from Book b
                    left join b.authors a
                    where lower(b.title) like lower(concat('%', :query, '%'))
                       or lower(coalesce(b.subtitle, '')) like lower(concat('%', :query, '%'))
                       or lower(coalesce(a, '')) like lower(concat('%', :query, '%'))
                    """
    )
    Page<Book> searchStoredBooks(@Param("query") String query, Pageable pageable);
}
