package hanu.fit.se2.repository;

import hanu.fit.se2.model.Book;
import hanu.fit.se2.model.User.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookRepository extends JpaRepository<Book, Long> {
    void deleteAllByIdInBatch(Iterable<Long> ids);
    Page<Book> findAll(Pageable pageable);
    Page<Book> findByUser(User user, Pageable pageable);

    @Query("SELECT b FROM Book b WHERE " +
            "LOWER(b.name) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(b.author) LIKE LOWER(CONCAT('%', :query, '%'))")
    Page<Book> searchByNameOrAuthor(@Param("query") String query, Pageable pageable);

    Page<Book> findDistinctByCategories_Id(Long categoryId, Pageable pageable);

}
