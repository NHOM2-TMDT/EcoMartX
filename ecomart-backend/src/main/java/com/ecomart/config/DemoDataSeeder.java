package com.ecomart.config;

import com.ecomart.config.seed.DemoCatalogSeeder;
import com.ecomart.config.seed.DemoContactSeeder;
import com.ecomart.config.seed.DemoCustomerSeeder;
import com.ecomart.config.seed.DemoOrderSeeder;
import com.ecomart.config.seed.DemoReturnSeeder;
import com.ecomart.config.seed.DemoReviewSeeder;
import com.ecomart.config.seed.DemoSeedContext;
import com.ecomart.config.seed.DemoShippingSeeder;
import com.ecomart.entity.enums.ContactStatus;
import com.ecomart.entity.enums.RoleName;
import com.ecomart.repository.ContactMessageRepository;
import com.ecomart.repository.OrderRepository;
import com.ecomart.repository.PaymentTransactionRepository;
import com.ecomart.repository.ProductRepository;
import com.ecomart.repository.ReturnRequestRepository;
import com.ecomart.repository.ReviewRepository;
import com.ecomart.repository.ShippingLogRepository;
import com.ecomart.repository.ShippingOrderRepository;
import com.ecomart.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Điều phối việc nạp dữ liệu demo. Bản thân class này rất mỏng: nó chỉ gọi các seeder theo domain
 * ({@link DemoCatalogSeeder}, {@link DemoCustomerSeeder}, {@link DemoOrderSeeder},
 * {@link DemoShippingSeeder}, {@link DemoReviewSeeder}, {@link DemoReturnSeeder},
 * {@link DemoContactSeeder}) trong CÙNG MỘT transaction, nên nếu một bước lỗi thì toàn bộ dữ liệu
 * demo được rollback thay vì để lại trạng thái nửa vời.
 *
 * <p>Chạy sau {@link DataInitializer} (role/trang nội dung/policy toàn sàn) và {@link DataSeeder}
 * (3 tài khoản nền). Dữ liệu cũ được dọn bởi {@link DemoDataResetter} khi {@code app.seed.demo.reset=true}.
 *
 * <p>Dữ liệu sinh tất định (Random có seed cố định) nên chạy lại luôn ra cùng bộ số liệu.
 */
@Component
@org.springframework.core.annotation.Order(10)
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.seed.demo.enabled", havingValue = "true", matchIfMissing = true)
public class DemoDataSeeder implements CommandLineRunner {

    private final DemoCatalogSeeder demoCatalogSeeder;
    private final DemoCustomerSeeder demoCustomerSeeder;
    private final DemoOrderSeeder demoOrderSeeder;
    private final DemoShippingSeeder demoShippingSeeder;
    private final DemoReviewSeeder demoReviewSeeder;
    private final DemoReturnSeeder demoReturnSeeder;
    private final DemoContactSeeder demoContactSeeder;
    private final DemoSeedContext demoSeedContext;

    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final ShippingOrderRepository shippingOrderRepository;
    private final ShippingLogRepository shippingLogRepository;
    private final ReviewRepository reviewRepository;
    private final ReturnRequestRepository returnRequestRepository;
    private final ContactMessageRepository contactMessageRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (demoSeedContext.isSkipped()) {
            return;
        }

        log.info("[Demo Seed] Bắt đầu nạp dữ liệu demo EcoMart (mật khẩu khách demo do DataSeeder/seed quy định).");

        demoCatalogSeeder.seed();
        demoCustomerSeeder.seed();
        demoOrderSeeder.seed();
        demoShippingSeeder.seed();
        demoReviewSeeder.seed();
        demoReturnSeeder.seed();
        demoContactSeeder.seed();

        log.info("[Demo Seed] HOÀN TẤT — sản phẩm: {}, khách hàng: {}, đơn hàng: {}, giao dịch: {}, "
                        + "vận đơn: {}, hành trình: {}, đánh giá: {}, đổi trả: {}, liên hệ mới: {}",
                productRepository.count(),
                userRepository.countByRoleName(RoleName.CUSTOMER.name()),
                orderRepository.count(),
                paymentTransactionRepository.count(),
                shippingOrderRepository.count(),
                shippingLogRepository.count(),
                reviewRepository.count(),
                returnRequestRepository.count(),
                contactMessageRepository.countByStatus(ContactStatus.NEW));
    }
}
