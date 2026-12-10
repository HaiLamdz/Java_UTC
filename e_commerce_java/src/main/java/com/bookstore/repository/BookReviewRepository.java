package com.bookstore.repository;

import com.bookstore.model.BookReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BookReviewRepository extends JpaRepository<BookReview, Long> {

    List<BookReview> findTop12ByBook_IdOrderByCreatedAtDesc(Long bookId);

    long countByBook_Id(Long bookId);

    Optional<BookReview> findByBook_IdAndUser_Id(Long bookId, Long userId);

    @Query("select coalesce(avg(r.rating), 0.0) from BookReview r where r.book.id = :bookId")
    Double averageRatingForBook(@Param("bookId") Long bookId);
}
