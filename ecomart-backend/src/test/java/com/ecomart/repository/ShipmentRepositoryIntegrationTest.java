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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class ShipmentRepositoryIntegrationTest {

    @Autowired
    private ShipmentRepository shipmentRepository;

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

    private Order order;

    @BeforeEach
    void setUp() {
        Role role = roleRepository.save(Role.builder().name("CUSTOMER").description("Role").build());
        User user = userRepository.save(User.builder().email("ship_user@example.com").passwordHash("hash").fullName("Ship User").role(role).build());

        Category category = categoryRepository.save(Category.builder().name("Category 1").description("cat-1").build());
        Brand brand = brandRepository.save(Brand.builder().name("Brand 1").description("brand-1").build());
        Product product = productRepository.save(Product.builder().name("Product 1").category(category).brand(brand).sellingPrice(BigDecimal.valueOf(100000)).build());

        order = orderRepository.save(Order.builder()
                .user(user)
                .orderCode("EM-20260820-SH001")
                .status(OrderStatus.CONFIRMED)
                .paymentMethod(PaymentMethod.COD)
                .paymentStatus(PaymentStatus.UNPAID)
                .totalAmount(BigDecimal.valueOf(100000))
                .subtotalAmount(BigDecimal.valueOf(100000))
                .shippingFee(BigDecimal.ZERO)
                .recipientName("User")
                .recipientPhone("0901234567")
                .deliveryAddress("HCM")
                .orderedAt(LocalDateTime.now())
                .confirmedAt(LocalDateTime.now())
                .build());
    }

    private Shipment newShipment(ShipmentStatus status, String trackingCode) {
        return Shipment.builder()
                .order(order)
                .shipmentType(ShipmentType.DELIVERY)
                .provider(ShippingProvider.MOCK)
                .trackingCode(trackingCode)
                .shippingFee(BigDecimal.ZERO)
                .status(status)
                .build();
    }

    @Test
    @DisplayName("Lưu shipment CREATED và truy vấn theo order_id sắp theo createdAt")
    void saveAndFindByOrderId_OrderedByCreatedAtAsc() {
        Shipment first = shipmentRepository.saveAndFlush(newShipment(ShipmentStatus.CREATED, "EM-TRACK-00001"));
        Shipment second = shipmentRepository.saveAndFlush(newShipment(ShipmentStatus.SHIPPED, "EM-TRACK-00002"));

        List<Shipment> shipments = shipmentRepository.findByOrderIdOrderByCreatedAtAsc(order.getId());

        assertThat(shipments).hasSize(2);
        assertThat(shipments.get(0).getId()).isEqualTo(first.getId());
        assertThat(shipments.get(1).getId()).isEqualTo(second.getId());
        assertThat(shipments.get(0).getStatus()).isEqualTo(ShipmentStatus.CREATED);
        assertThat(shipments.get(1).getStatus()).isEqualTo(ShipmentStatus.SHIPPED);
    }

    @Test
    @DisplayName("findByOrderId trả về toàn bộ shipment của đơn (kể cả đã hủy)")
    void findByOrderId_ReturnsAllIncludingCancelled() {
        Shipment active = shipmentRepository.saveAndFlush(newShipment(ShipmentStatus.CREATED, "EM-TRACK-00003"));
        Shipment cancelled = shipmentRepository.saveAndFlush(newShipment(ShipmentStatus.CANCELLED, "EM-TRACK-00004"));

        List<Shipment> shipments = shipmentRepository.findByOrderId(order.getId());

        assertThat(shipments).extracting(Shipment::getId).containsExactlyInAnyOrder(active.getId(), cancelled.getId());
        assertThat(shipments).extracting(Shipment::getStatus)
                .containsExactlyInAnyOrder(ShipmentStatus.CREATED, ShipmentStatus.CANCELLED);
    }
}