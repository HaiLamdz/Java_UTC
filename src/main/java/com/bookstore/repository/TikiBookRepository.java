package com.bookstore.repository;

import com.bookstore.model.TikiBook;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TikiBookRepository extends JpaRepository<TikiBook, Long> {
    Optional<TikiBook> findByTikiProductId(String tikiProductId);
    List<TikiBook> findAllByOrderByImportedAtDesc();
}
