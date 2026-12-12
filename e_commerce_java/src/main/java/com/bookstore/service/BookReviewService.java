package com.bookstore.service;

import com.bookstore.model.Book;
import com.bookstore.model.BookReview;
import com.bookstore.model.User;
import com.bookstore.repository.BookRepository;
import com.bookstore.repository.BookReviewRepository;
import com.bookstore.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class BookReviewService {

    private final BookReviewRepository reviewRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;

    public BookReviewService(BookReviewRepository reviewRepository,
                             BookRepository bookRepository,
                             UserRepository userRepository) {
        this.reviewRepository = reviewRepository;
        this.bookRepository = bookRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public ReviewData getReviewData(Long bookId, User currentUser) {
        BookReview currentReview = currentUser == null ? null
                : reviewRepository.findByBook_IdAndUser_Id(bookId, currentUser.getId()).orElse(null);
        Double average = reviewRepository.averageRatingForBook(bookId);
        return new ReviewData(
                reviewRepository.countByBook_Id(bookId),
                average == null ? 0.0 : average,
                reviewRepository.findTop12ByBook_IdOrderByCreatedAtDesc(bookId),
                currentReview
        );
    }

    public void saveReview(Long bookId, User sessionUser, int rating, String comment) {
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Vui lòng chọn số sao từ 1 đến 5.");
        }
        String cleanComment = comment == null ? "" : comment.trim();
        if (cleanComment.length() < 5) {
            throw new IllegalArgumentException("Nhận xét cần có ít nhất 5 ký tự.");
        }
        if (cleanComment.length() > 1000) {
            throw new IllegalArgumentException("Nhận xét không được vượt quá 1.000 ký tự.");
        }

        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sách để đánh giá."));
        User user = userRepository.findById(sessionUser.getId())
                .orElseThrow(() -> new IllegalArgumentException("Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."));

        BookReview review = reviewRepository.findByBook_IdAndUser_Id(bookId, user.getId())
                .orElseGet(BookReview::new);
        if (review.getId() == null) {
            review.setBook(book);
            review.setUser(user);
            review.setCreatedAt(LocalDateTime.now());
        } else {
            review.setUpdatedAt(LocalDateTime.now());
        }
        review.setRating(rating);
        review.setComment(cleanComment);
        reviewRepository.save(review);
    }

    public record ReviewData(long count, double average, List<BookReview> latest, BookReview currentUserReview) { }
}
