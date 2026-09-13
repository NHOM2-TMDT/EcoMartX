package com.ecomart.config.seed;

import com.ecomart.entity.Address;
import com.ecomart.entity.Brand;
import com.ecomart.entity.Category;
import com.ecomart.entity.Certification;
import com.ecomart.entity.Order;
import com.ecomart.entity.Product;
import com.ecomart.entity.User;
import com.ecomart.repository.OrderRepository;
import com.ecomart.repository.UserRepository;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Vùng nhớ chia sẻ giữa các Demo seeder đã được tách theo domain.
 *
 * <p>Catalog seeder tạo danh mục/sản phẩm, Customer seeder tạo khách hàng + địa chỉ,
 * Order seeder tạo đơn hàng… Các seeder chạy sau (vận đơn, đánh giá, đổi trả) đọc lại dữ liệu
 * đã tạo qua context này thay vì truy vấn lại database, nhờ vậy mỗi seeder chỉ lo một domain.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DemoSeedContext {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    @Value("${app.seed.demo.reset:true}")
    private boolean resetEnabled;

    /** null = chưa xác định; chỉ tính một lần cho toàn bộ quá trình seed. */
    private Boolean skipSeed;

    @Getter
    private final Map<String, Certification> certifications = new LinkedHashMap<>();

    @Getter
    private final Map<String, Category> categories = new LinkedHashMap<>();

    @Getter
    private final Map<String, Brand> brands = new LinkedHashMap<>();

    /** Toàn bộ sản phẩm demo (kể cả sản phẩm đang hết hàng). */
    @Getter
    private final List<Product> products = new ArrayList<>();

    /** Sản phẩm còn hàng — dùng để sinh đơn hàng/danh mục. */
    @Getter
    private final List<Product> sellableProducts = new ArrayList<>();

    @Getter
    private final List<User> customers = new ArrayList<>();

    @Getter
    private final Map<Long, Address> defaultAddresses = new LinkedHashMap<>();

    @Getter
    private final List<Order> orders = new ArrayList<>();

    /** 10 đơn "kịch bản" phục vụ các màn hình đặc biệt (hoàn tiền, giao thất bại, đổi trả…). */
    @Getter
    @Setter
    private DemoScenarioOrders scenarioOrders;

    /** Đơn giao thất bại → hoàn về kho, cần vận đơn RETURNED_TO_SENDER đặc biệt. */
    @Getter
    @Setter
    private Order deliveryFailedOrder;

    /**
     * Khi {@code app.seed.demo.reset=false} và database đã có dữ liệu nghiệp vụ thì bỏ qua toàn bộ
     * phần demo để tránh tạo trùng đơn hàng/khách hàng.
     */
    public boolean isSkipped() {
        if (skipSeed == null) {
            skipSeed = !resetEnabled && (orderRepository.count() > 0 || userRepository.count() > 3);
            if (skipSeed) {
                log.info("[Demo Seed] app.seed.demo.reset=false và database đã có dữ liệu — bỏ qua phần demo. "
                        + "Đặt APP_SEED_DEMO_RESET=true nếu muốn dựng lại dữ liệu demo.");
            }
        }
        return skipSeed;
    }
}
