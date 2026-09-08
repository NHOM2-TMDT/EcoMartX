package com.ecomart.repository;

import com.ecomart.entity.*;
import com.ecomart.entity.enums.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class RefundRepositoryIntegrationTest {

    @Autowired
    private RefundRepository refundRepository;

    @Autowired
    private ReturnRequestRepository returnRequestRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private BrandRepository brandRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    private ReturnRequest returnRequest;

    @BeforeEach
    void setUp() {
        Role role = roleRepository.save(Role.builder().name("CUSTOMER").description("Role").build());
        User user = userRepository.save(User.builder().email("refund_user@example.com").passwordHash("hash").fullName("Refund User").role(role).build());

        Category category = categoryRepository.save(Category.builder().name("Category 1").description("cat-1").build());
        Brand brand = brandRepository.save(Brand.builder().name("Brand 1").description("brand-1").build());
        Product product = productRepository.save(Product.builder().name("Product 1").category(category).brand(brand).sellingPrice(BigDecimal.valueOf(100000)).build());

        Order order = orderRepository.save(Order.builder()
                .user(user)
                .orderCode("EM-20260820-RF001")
                .status(OrderStatus.COMPLETED)
                .paymentMethod(PaymentMethod.COD)
                .paymentStatus(PaymentStatus.PAID)
                .totalAmount(BigDecimal.valueOf(100000))
                .subtotalAmount(BigDecimal.valueOf(100000))
                .shippingFee(BigDecimal.ZERO)
                .recipientName("User")
                .recipientPhone("0901234567")
                .deliveryAddress("HCM")
                .orderedAt(LocalDateTime.now())
                .completedAt(LocalDateTime.now())
                .build());

        OrderItem orderItem = orderItemRepository.save(OrderItem.builder()
                .order(order)
                .product(product)
                .productName("Product 1")
                .unitPrice(BigDecimal.valueOf(100000))
                .quantity(1)
                .lineTotal(BigDecimal.valueOf(100000))
                .build());

        returnRequest = returnRequestRepository.save(ReturnRequest.builder()
                .orderItem(orderItem)
                .user(user)
                .requestedQuantity(1)
                .reason(ReturnReason.DEFECTIVE)
                .status(ReturnRequestStatus.RECEIVED)
                .requestedAt(LocalDateTime.now())
                .build());
    }

    @Test
    @DisplayName("Lưu refund cho return request và truy vấn theo return_request_id")
    void saveRefund_AndFindByReturnRequestId() {
        Refund refund = Refund.builder()
                .returnRequest(returnRequest)
                .amount(BigDecimal.valueOf(100000))
                .status(RefundStatus.PENDING)
                .method(RefundMethod.BANK_TRANSFER)
                .build();
        refundRepository.saveAndFlush(refund);

        Refund found = refundRepository.findByReturnRequestId(returnRequest.getId()).orElse(null);

        assertThat(found).isNotNull();
        assertThat(found.getAmount()).isEqualByComparingTo("100000");
        assertThat(found.getMethod()).isEqualTo(RefundMethod.BANK_TRANSFER);
    }

    @Test
    @DisplayName("Ném DataIntegrityViolationException khi tạo refund thứ 2 cho cùng return request (MVP 1:1)")
    void saveRefund_ThrowsDataIntegrityViolationException_WhenDuplicateReturnRequest() {
        refundRepository.saveAndFlush(Refund.builder()
                .returnRequest(returnRequest)
                .amount(BigDecimal.valueOf(100000))
                .status(RefundStatus.PENDING)
                .method(RefundMethod.CASH)
                .build());

        Refund duplicate = Refund.builder()
                .returnRequest(returnRequest)
                .amount(BigDecimal.valueOf(50000))
                .status(RefundStatus.PENDING)
                .method(RefundMethod.CASH)
                .build();

        assertThatThrownBy(() -> refundRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}