package com.ecomart.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

/**
 * Dọn dữ liệu nghiệp vụ trước khi DemoDataSeeder tạo lại dữ liệu demo.
 *
 * <p>Đây là tác vụ PHÁ HỦY (xóa dữ liệu), nên được kiểm soát bởi:
 * <ul>
 *     <li>{@code app.seed.demo.enabled} — tắt là không đụng tới database (mặc định bật).</li>
 *     <li>{@code app.seed.demo.reset} — tắt để chỉ seed thêm, không xóa (mặc định bật).</li>
 *     <li>Guard profile: có profile chứa {@code prod} thì luôn bỏ qua, dù cờ có bật.</li>
 * </ul>
 *
 * <p>Chỉ xóa dữ liệu, KHÔNG xóa/đổi cấu trúc bảng hay sequence. Chuỗi DELETE được xếp theo đúng
 * thứ tự khóa ngoại (con trước, cha sau) và dùng SQL thuần nên chạy được trên cả PostgreSQL lẫn H2.
 */
@Component
@Order(1)
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.seed.demo.enabled", havingValue = "true", matchIfMissing = true)
public class DemoDataResetter implements CommandLineRunner {

    /**
     * Thứ tự xóa bắt buộc: mọi bảng có khóa ngoại phải đứng trước bảng mà nó tham chiếu.
     */
    private static final List<String> TABLES_IN_DELETE_ORDER = List.of(
            "reviews",
            "return_request_evidences",
            "return_request_items",
            "shipping_logs",
            "shipping_orders",
            "return_requests",
            "payment_transactions",
            "order_items",
            "orders",
            "cart_items",
            "carts",
            "addresses",
            "product_images",
            "inventories",
            "product_certifications",
            "policies",
            "products",
            "categories",
            "brands",
            "certifications",
            "contact_messages",
            "password_reset_tokens",
            "email_verification_tokens",
            "content_pages",
            "store_settings"
    );

    private final JdbcTemplate jdbcTemplate;
    private final Environment environment;

    @Value("${app.seed.demo.reset:true}")
    private boolean resetEnabled;

    @Override
    public void run(String... args) {
        if (!resetEnabled) {
            log.info("[Demo Seed] app.seed.demo.reset=false — giữ nguyên dữ liệu hiện có, chỉ seed thêm nếu trống.");
            return;
        }

        if (isProtectedProfile()) {
            log.warn("[Demo Seed] Phát hiện profile production ({}) — BỎ QUA bước dọn dữ liệu để bảo vệ database.",
                    String.join(",", environment.getActiveProfiles()));
            return;
        }

        log.warn("[Demo Seed] CHẾ ĐỘ DEMO: đang xóa dữ liệu nghiệp vụ để seed lại từ đầu. "
                + "Đặt APP_SEED_DEMO_RESET=false nếu muốn giữ dữ liệu đang thao tác.");

        int deletedRows = 0;
        for (String table : TABLES_IN_DELETE_ORDER) {
            deletedRows += deleteQuietly(table);
        }
        deletedRows += deleteCustomersQuietly();

        log.warn("[Demo Seed] Đã dọn {} bản ghi nghiệp vụ cũ (tài khoản ADMIN/MANAGER được giữ nguyên).", deletedRows);
    }

    private int deleteQuietly(String table) {
        try {
            return jdbcTemplate.update("DELETE FROM " + table);
        } catch (DataAccessException ex) {
            // Lần chạy đầu tiên schema có thể chưa được Hibernate tạo xong (ddl-auto: update).
            log.debug("[Demo Seed] Bỏ qua bảng '{}': {}", table, ex.getMostSpecificCause().getMessage());
            return 0;
        }
    }

    /** Chỉ xóa tài khoản CUSTOMER; giữ ADMIN/MANAGER để không phải phụ thuộc thứ tự seed. */
    private int deleteCustomersQuietly() {
        try {
            return jdbcTemplate.update(
                    "DELETE FROM users WHERE role_id IN (SELECT id FROM roles WHERE name = ?)", "CUSTOMER");
        } catch (DataAccessException ex) {
            log.debug("[Demo Seed] Bỏ qua việc xóa tài khoản CUSTOMER: {}", ex.getMostSpecificCause().getMessage());
            return 0;
        }
    }

    private boolean isProtectedProfile() {
        for (String profile : environment.getActiveProfiles()) {
            if (profile.toLowerCase(Locale.ROOT).contains("prod")) {
                return true;
            }
        }
        for (String profile : environment.getDefaultProfiles()) {
            if (profile.toLowerCase(Locale.ROOT).contains("prod")) {
                return true;
            }
        }
        return false;
    }
}
