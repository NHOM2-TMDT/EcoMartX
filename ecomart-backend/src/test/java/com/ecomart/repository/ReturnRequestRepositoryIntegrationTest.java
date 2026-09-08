package com.ecomart.repository;

import com.ecomart.entity.*;
import com.ecomart.entity.enums.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class ReturnRequestRepositoryIntegrationTest {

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

    private OrderItem orderItem;

    @BeforeEach
    void setUp() {
        Role role = roleRepository.save(Role.builder().name("CUSTOMER").description("Role").build());
        User user = userRepository.save(User.builder().email("return_user@example.com").passwordHash("hash").fullName("Return User").role(role).build());

        Category category = categoryRepository.save(Category.builder().name("Category 1").description("cat-1").build());
        Brand brand = brandRepository.save(Brand.builder().name("Brand 1").description("brand-1").build());
        Product product = productRepository.save(Product.builder().name("Product 1").category(category).brand(brand).sellingPrice(BigDecimal.valueOf(100000)).build());

        Order order = orderRepository.save(Order.builder()
                .user(user)
                .orderCode("EM-20260820-RT001")
                .status(OrderStatus.COMPLETED)
                .paymentMethod(PaymentMethod.COD)
                .paymentStatus(PaymentStatus.PAID)
                .totalAmount(BigDecimal.valueOf(200000))
                .subtotalAmount(BigDecimal.valueOf(200000))
                .shippingFee(BigDecimal.ZERO)
                .recipientName("User")
                .recipientPhone("0901234567")
                .deliveryAddress("HCM")
                .orderedAt(LocalDateTime.now())
                .completedAt(LocalDateTime.now())
                .build());

        orderItem = orderItemRepository.save(OrderItem.builder()
                .order(order)
                .product(product)
                .productName("Product 1")
                .unitPrice(BigDecimal.valueOf(100000))
                .quantity(2)
                .lineTotal(BigDecimal.valueOf(200000))
                .build());
    }

    @Test
    @DisplayName("sumActiveRequestedQuantity trả 0 khi chưa có return request")
    void sumActiveRequestedQuantity_ReturnsZero_WhenNoRequests() {
        Integer sum = returnRequestRepository.sumActiveRequestedQuantity(orderItem.getId());
        assertThat(sum).isZero();
    }

    @Test
    @DisplayName("sumActiveRequestedQuantity chỉ tính các request không bị REJECTED (RET-05)")
    void sumActiveRequestedQuantity_ExcludesRejectedRequests() {
        saveReturnRequest(ReturnRequestStatus.APPROVED, 1);
        saveReturnRequest(ReturnRequestStatus.REJECTED, 5);

        Integer sum = returnRequestRepository.sumActiveRequestedQuantity(orderItem.getId());

        // APPROVED (1) được tính; REJECTED (5) bị loại
        assertThat(sum).isEqualTo(1);
    }

    @Test
    @DisplayName("findByOrderItem_Order_Id trả về tất cả return request của đơn")
    void findByOrderItem_Order_Id_ReturnsAllRequestsOfOrder() {
        saveReturnRequest(ReturnRequestStatus.REQUESTED, 1);
        saveReturnRequest(ReturnRequestStatus.APPROVED, 1);

        assertThat(returnRequestRepository.findByOrderItem_Order_Id(orderItem.getOrder().getId())).hasSize(2);
    }

    private void saveReturnRequest(ReturnRequestStatus status, int quantity) {
        returnRequestRepository.save(ReturnRequest.builder()
                .orderItem(orderItem)
                .user(orderItem.getOrder().getUser())
                .requestedQuantity(quantity)
                .reason(ReturnReason.DAMAGED)
                .status(status)
                .requestedAt(LocalDateTime.now())
                .build());
    }
}