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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class EvidenceImageRepositoryIntegrationTest {

    @Autowired
    private EvidenceImageRepository evidenceImageRepository;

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
        User user = userRepository.save(User.builder().email("evidence_user@example.com").passwordHash("hash").fullName("Evidence User").role(role).build());

        Category category = categoryRepository.save(Category.builder().name("Category 1").description("cat-1").build());
        Brand brand = brandRepository.save(Brand.builder().name("Brand 1").description("brand-1").build());
        Product product = productRepository.save(Product.builder().name("Product 1").category(category).brand(brand).sellingPrice(BigDecimal.valueOf(100000)).build());

        Order order = orderRepository.save(Order.builder()
                .user(user)
                .orderCode("EM-20260820-EV001")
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
                .reason(ReturnReason.DAMAGED)
                .status(ReturnRequestStatus.REQUESTED)
                .requestedAt(LocalDateTime.now())
                .build());
    }

    @Test
    @DisplayName("Lưu evidence image cho return request và truy vấn theo return_request_id")
    void saveEvidenceImage_AndFindByReturnRequestId() {
        EvidenceImage image = EvidenceImage.builder()
                .storageKey("evidence/return/unique-key-001")
                .url("https://storage.example.com/evidence/return/unique-key-001")
                .requestType(EvidenceRequestType.RETURN)
                .returnRequest(returnRequest)
                .displayOrder(1)
                .build();
        evidenceImageRepository.saveAndFlush(image);

        List<EvidenceImage> found = evidenceImageRepository.findByReturnRequestId(returnRequest.getId());

        assertThat(found).hasSize(1);
        assertThat(found.get(0).getStorageKey()).isEqualTo("evidence/return/unique-key-001");
    }

    @Test
    @DisplayName("Ném DataIntegrityViolationException khi storage_key trùng (unique toàn hệ thống)")
    void saveEvidenceImage_ThrowsDataIntegrityViolationException_WhenDuplicateStorageKey() {
        evidenceImageRepository.saveAndFlush(EvidenceImage.builder()
                .storageKey("evidence/shared-duplicate")
                .url("https://storage.example.com/evidence/shared-duplicate")
                .requestType(EvidenceRequestType.RETURN)
                .returnRequest(returnRequest)
                .build());

        EvidenceImage duplicate = EvidenceImage.builder()
                .storageKey("evidence/shared-duplicate")
                .url("https://storage.example.com/evidence/shared-duplicate-2")
                .requestType(EvidenceRequestType.RETURN)
                .returnRequest(returnRequest)
                .build();

        assertThatThrownBy(() -> evidenceImageRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}