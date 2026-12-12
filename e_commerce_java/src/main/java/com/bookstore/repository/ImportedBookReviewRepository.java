package com.bookstore.repository;

import com.bookstore.model.ImportedBookReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ImportedBookReviewRepository extends JpaRepository<ImportedBookReview, Long> {

    boolean existsByBook_IdAndSourceReviewId(Long bookId, String sourceReviewId);

    List<ImportedBookReview> findTop10ByBook_IdOrderByReviewedAtDesc(Long bookId);
}
