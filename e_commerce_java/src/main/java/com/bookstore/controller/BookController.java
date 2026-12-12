package com.bookstore.controller;

import com.bookstore.dto.AiChatRequest;
import com.bookstore.dto.AiChatResponse;
import com.bookstore.dto.AiSummaryDto;
import com.bookstore.model.Book;
import com.bookstore.model.BookVariant;
import com.bookstore.model.User;
import com.bookstore.service.BookReviewService;
import com.bookstore.service.AiBookSummaryService;
import com.bookstore.service.BookService;
import com.bookstore.model.TikiReview;
import com.bookstore.repository.TikiBookRepository;
import com.bookstore.repository.TikiReviewRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.Map;

@Controller
public class BookController {

    private final BookService bookService;
    private final AiBookSummaryService aiBookSummaryService;
    private final BookReviewService bookReviewService;
    private final TikiBookRepository tikiBookRepository;
    private final TikiReviewRepository tikiReviewRepository;

    public BookController(BookService bookService,
                          AiBookSummaryService aiBookSummaryService,
                          BookReviewService bookReviewService,
                          TikiBookRepository tikiBookRepository,
                          TikiReviewRepository tikiReviewRepository) {
        this.bookService = bookService;
        this.aiBookSummaryService = aiBookSummaryService;
        this.bookReviewService = bookReviewService;
        this.tikiBookRepository = tikiBookRepository;
        this.tikiReviewRepository = tikiReviewRepository;
    }

    /**
     * Trang chi tiết sách: Hiển thị thông tin sách, các biến thể và Trợ lý AI kiểu Tiki
     */
    @GetMapping("/books/{id}")
    public String bookDetails(@PathVariable("id") Long id, Model model, HttpSession session) {
        Book book = bookService.getBookById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sách với ID: " + id));

        BookVariant defaultVariant = book.getDefaultVariant();

        model.addAttribute("book", book);
        model.addAttribute("defaultVariant", defaultVariant);
        User currentUser = (User) session.getAttribute("CLIENT_USER");
        BookReviewService.ReviewData reviewData = bookReviewService.getReviewData(id, currentUser);
        long importedCount = book.getSourceReviewCount() == null ? 0 : book.getSourceReviewCount();
        double importedAverage = book.getSourceRatingAverage() == null ? 0.0 : book.getSourceRatingAverage();
        long totalReviewCount = reviewData.count() + importedCount;
        double totalReviewAverage = totalReviewCount == 0 ? 0.0
                : (reviewData.average() * reviewData.count() + importedAverage * importedCount) / totalReviewCount;
        model.addAttribute("reviewCount", totalReviewCount);
        model.addAttribute("reviewAverage", totalReviewAverage);
        model.addAttribute("bookReviews", reviewData.latest());
        model.addAttribute("currentBookReview", reviewData.currentUserReview());
        var tikiReviews = book.getTikiProductId() == null ? java.util.List.<TikiReview>of()
                : tikiBookRepository.findByTikiProductId(book.getTikiProductId())
                .map(source -> tikiReviewRepository.findByTikiBookIdOrderByReviewedAtDesc(source.getId()))
                .orElse(java.util.List.of());
        model.addAttribute("tikiReviews", tikiReviews);
        return "books/detail";
    }

    @PostMapping("/books/{id}/reviews")
    public String saveBookReview(@PathVariable("id") Long id,
                                 @RequestParam int rating,
                                 @RequestParam String comment,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        User currentUser = (User) session.getAttribute("CLIENT_USER");
        if (currentUser == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng đăng nhập để gửi đánh giá.");
            return "redirect:/login";
        }

        try {
            bookReviewService.saveReview(id, currentUser, rating, comment);
            redirectAttributes.addFlashAttribute("successMessage", "Cảm ơn bạn đã chia sẻ cảm nhận về cuốn sách!");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("reviewError", ex.getMessage());
        }
        return "redirect:/books/" + id + "#reviews";
    }

    /**
     * REST API: Trợ lý AI tóm tắt nội dung cuốn sách khi người đọc bấm "Xem thêm Tóm tắt nội dung sách"
     */
    @PostMapping("/api/books/{id}/ai-summary")
    @ResponseBody
    public ResponseEntity<?> generateAiSummaryApi(@PathVariable("id") Long id,
                                                  @RequestParam(value = "refresh", defaultValue = "false") boolean refresh) {
        try {
            AiSummaryDto dto = aiBookSummaryService.getOrGenerateSummary(id, refresh);
            return ResponseEntity.ok(dto);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * REST API: Trợ lý AI trả lời hội thoại tiếp nối của người đọc trong khung chat (Multi-turn Q&A)
     */
    @PostMapping("/api/books/{id}/ai-chat")
    @ResponseBody
    public ResponseEntity<?> chatWithBookAiApi(@PathVariable("id") Long id,
                                               @RequestBody AiChatRequest request) {
        try {
            AiChatResponse response = aiBookSummaryService.chatAboutBook(id, request);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * REST API: Lấy thông tin biến thể theo ID (Dùng cho Javascript AJAX cập nhật giá & tồn kho tức thì trên giao diện)
     */
    @GetMapping("/api/variants/{id}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getVariantApi(@PathVariable("id") Long id) {
        return bookService.getVariantById(id)
                .map(variant -> {
                    Map<String, Object> res = new HashMap<>();
                    res.put("id", variant.getId());
                    res.put("variantName", variant.getVariantName());
                    res.put("sku", variant.getSku());
                    res.put("price", variant.getPrice());
                    res.put("originalPrice", variant.getOriginalPrice());
                    res.put("stockQuantity", variant.getStockQuantity());
                    res.put("inStock", variant.isInStock());
                    res.put("discountPercent", variant.getDiscountPercent());
                    return ResponseEntity.ok(res);
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
