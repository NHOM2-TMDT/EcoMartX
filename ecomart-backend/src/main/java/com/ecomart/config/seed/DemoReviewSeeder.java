package com.ecomart.config.seed;

import com.ecomart.entity.Order;
import com.ecomart.entity.OrderItem;
import com.ecomart.entity.Review;
import com.ecomart.entity.enums.OrderStatus;
import com.ecomart.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Seeder domain ĐÁNH GIÁ: đánh giá trên các mặt hàng của đơn đã hoàn thành, đủ 5 mức sao
 * (để báo cáo Review Insights có phân bố rating), kèm vài đánh giá đang bị ẩn cho màn kiểm duyệt.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DemoReviewSeeder {

    /** Tỷ lệ phân bố rating cố định để báo cáo luôn có đủ 5 mức sao. */
    private static final int[] RATING_PATTERN = {
            5, 5, 4, 5, 4, 3, 5, 4, 2, 5, 4, 5, 3, 4, 5, 1, 5, 4, 3, 5,
            4, 5, 5, 4, 3, 5, 4, 2, 5, 4, 5, 3, 4, 5, 1, 5, 4, 3, 5, 4,
            5, 5, 2, 4, 5, 4, 5, 3, 4, 5
    };

    private static final Set<Integer> HIDDEN_REVIEW_INDEXES = Set.of(7, 23, 39);

    private final ReviewRepository reviewRepository;
    private final DemoSeedSupport support;
    private final DemoSeedContext context;

    public void seed() {
        if (context.isSkipped()) {
            return;
        }

        List<OrderItem> completedItems = new ArrayList<>();
        for (Order order : context.getOrders()) {
            if (order.getStatus() != OrderStatus.COMPLETED || order.getItems() == null) {
                continue;
            }
            completedItems.addAll(order.getItems());
        }
        completedItems.sort(Comparator.comparing((OrderItem item) -> item.getOrder().getOrderedAt()));

        Map<Integer, Integer> commentCursor = new HashMap<>();
        int reviewCount = Math.min(RATING_PATTERN.length, completedItems.size());

        for (int i = 0; i < reviewCount; i++) {
            OrderItem item = completedItems.get(i);
            Order order = item.getOrder();
            int rating = RATING_PATTERN[i];

            List<String> comments = support.reviewComments(rating);
            int cursor = commentCursor.getOrDefault(rating, 0);
            commentCursor.put(rating, cursor + 1);

            LocalDateTime createdAt = order.getCompletedAt() != null
                    ? order.getCompletedAt().plusDays(1 + (i % 5)).plusHours(i % 9)
                    : LocalDateTime.now().minusDays(20 - (i % 15));

            Review review = reviewRepository.saveAndFlush(Review.builder()
                    .user(order.getUser())
                    .product(item.getProduct())
                    .orderItem(item)
                    .rating(rating)
                    .comment(comments.get(cursor % comments.size()))
                    .isVisible(!HIDDEN_REVIEW_INDEXES.contains(i))
                    .build());
            support.backdate("reviews", "created_at", review.getId(), createdAt);
        }

        log.info("[Demo Seed][Review] {} đánh giá ({} đánh giá đang ẩn để thử màn kiểm duyệt), điểm trung bình sẽ được tính tự động.",
                reviewCount, Math.min(HIDDEN_REVIEW_INDEXES.size(), reviewCount));
    }
}
