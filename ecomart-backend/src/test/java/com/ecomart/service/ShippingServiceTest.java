package com.ecomart.service;

import com.ecomart.dto.request.ShipmentUpdateRequest;
import com.ecomart.dto.response.ShipmentResponse;
import com.ecomart.dto.response.ShippingQuoteResponse;
import com.ecomart.entity.Address;
import com.ecomart.entity.Cart;
import com.ecomart.entity.CartItem;
import com.ecomart.entity.Order;
import com.ecomart.entity.Product;
import com.ecomart.entity.Shipment;
import com.ecomart.entity.User;
import com.ecomart.entity.enums.OrderStatus;
import com.ecomart.entity.enums.PaymentMethod;
import com.ecomart.entity.enums.PaymentStatus;
import com.ecomart.entity.enums.ShipmentStatus;
import com.ecomart.entity.enums.ShipmentType;
import com.ecomart.entity.enums.ShippingProvider;
import com.ecomart.exception.ConflictException;
import com.ecomart.exception.ForbiddenException;
import com.ecomart.exception.ResourceNotFoundException;
import com.ecomart.exception.UnprocessableEntityException;
import com.ecomart.repository.AddressRepository;
import com.ecomart.repository.CartRepository;
import com.ecomart.repository.OrderRepository;
import com.ecomart.repository.ShipmentRepository;
import com.ecomart.service.impl.ShippingServiceImpl;
import com.ecomart.service.shipping.ShippingProviderAdapter;
import com.ecomart.service.shipping.ShippingQuote;
import com.ecomart.service.shipping.ShippingQuoteRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShippingServiceTest {

    @Mock
    private AddressRepository addressRepository;
    @Mock
    private CartRepository cartRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ShipmentRepository shipmentRepository;
    @Mock
    private ShippingProviderAdapter shippingProviderAdapter;

    @InjectMocks
    private ShippingServiceImpl shippingService;

    private User user;
    private Address address;
    private Product product;
    private Cart cart;
    private CartItem cartItem;
    private Order order;
    private Shipment shipment;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1L).email("customer@example.com").fullName("Nguyen Van A").build();

        address = Address.builder()
                .id(10L)
                .user(user)
                .recipientName("Nguyen Van A")
                .recipientPhone("0901234567")
                .addressDetail("123 Street")
                .ward("Ward 1")
                .district("District 1")
                .province("TP. HCM")
                .build();

        product = Product.builder()
                .id(100L)
                .name("Bình giữ nhiệt Eco")
                .sellingPrice(BigDecimal.valueOf(200000))
                .isVisible(true)
                .build();

        cartItem = CartItem.builder().id(1L).product(product).quantity(2).build();
        cart = Cart.builder().id(1L).user(user).items(new ArrayList<>(List.of(cartItem))).build();

        order = Order.builder()
                .id(1000L)
                .user(user)
                .orderCode("EM-20260820-0001")
                .status(OrderStatus.CONFIRMED)
                .paymentMethod(PaymentMethod.COD)
                .paymentStatus(PaymentStatus.UNPAID)
                .totalAmount(BigDecimal.valueOf(400000))
                .subtotalAmount(BigDecimal.valueOf(400000))
                .shippingFee(BigDecimal.ZERO)
                .deliveryAddress("123 Street, Ward 1, District 1, TP. HCM")
                .items(new ArrayList<>())
                .paymentTransactions(new ArrayList<>())
                .build();

        shipment = Shipment.builder()
                .id(7001L)
                .order(order)
                .shipmentType(ShipmentType.DELIVERY)
                .provider(ShippingProvider.MOCK)
                .shippingFee(BigDecimal.ZERO)
                .status(ShipmentStatus.CREATED)
                .build();
    }

    private void stubFreeQuote() {
        when(shippingProviderAdapter.quote(any(ShippingQuoteRequest.class)))
                .thenReturn(new ShippingQuote(ShippingProvider.MOCK, BigDecimal.ZERO, LocalDateTime.now().plusDays(3)));
    }

    // ==========================================
    // QUOTE
    // ==========================================

    @Test
    @DisplayName("Quote phí cho user: tính subtotal từ giỏ hàng, trả fee + ETA từ adapter")
    void quoteForUser_Success() {
        stubFreeQuote();
        when(addressRepository.findById(10L)).thenReturn(Optional.of(address));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));

        ShippingQuoteResponse response = shippingService.quoteForUser(1L, 10L);

        assertThat(response).isNotNull();
        assertThat(response.getProvider()).isEqualTo(ShippingProvider.MOCK);
        assertThat(response.getShippingFee()).isEqualByComparingTo("0");
        assertThat(response.getEstimatedDeliveryAt()).isNotNull();
    }

    @Test
    @DisplayName("Ném 403 khi quote bằng địa chỉ của người khác")
    void quoteForUser_Throws403_WhenAddressNotOwned() {
        User other = User.builder().id(2L).build();
        address.setUser(other);
        when(addressRepository.findById(10L)).thenReturn(Optional.of(address));

        assertThatThrownBy(() -> shippingService.quoteForUser(1L, 10L))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("không thuộc quyền sở hữu");
    }

    @Test
    @DisplayName("Ném 422 khi giỏ hàng trống")
    void quoteForUser_Throws422_WhenCartEmpty() {
        when(addressRepository.findById(10L)).thenReturn(Optional.of(address));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
        cart.getItems().clear();

        assertThatThrownBy(() -> shippingService.quoteForUser(1L, 10L))
                .isInstanceOf(UnprocessableEntityException.class)
                .hasMessageContaining("Giỏ hàng đang trống");
    }

    // ==========================================
    // CREATE / UPDATE SHIPMENT
    // ==========================================

    @Test
    @DisplayName("Admin tạo shipment CREATED cho đơn CONFIRMED khi chưa có")
    void createShipment_Success_FromConfirmed() {
        stubFreeQuote();
        when(orderRepository.findById(1000L)).thenReturn(Optional.of(order));
        when(shipmentRepository.findByOrderId(1000L)).thenReturn(new ArrayList<>());
        when(shipmentRepository.save(any(Shipment.class))).thenAnswer(inv -> inv.getArgument(0));

        ShipmentResponse response = shippingService.createShipment(1000L);

        assertThat(response).isNotNull();
        assertThat(response.getStatus()).isEqualTo(ShipmentStatus.CREATED);
        assertThat(response.getShipmentType()).isEqualTo(ShipmentType.DELIVERY);
        assertThat(response.getShippingFee()).isEqualByComparingTo("0");
        assertThat(response.getEstimatedDeliveryAt()).isNotNull();
        assertThat(order.getEstimatedDeliveryAt()).isNotNull();
    }

    @Test
    @DisplayName("Ném 409 khi tạo shipment cho đơn chưa xác nhận")
    void createShipment_Throws409_WhenOrderNotConfirmed() {
        order.setStatus(OrderStatus.PENDING);
        when(orderRepository.findById(1000L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> shippingService.createShipment(1000L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Đã xác nhận (CONFIRMED)");
    }

    @Test
    @DisplayName("Ném 409 khi đơn đã có shipment giao hàng")
    void createShipment_Throws409_WhenAlreadyHasDeliveryShipment() {
        when(orderRepository.findById(1000L)).thenReturn(Optional.of(order));
        when(shipmentRepository.findByOrderId(1000L)).thenReturn(new ArrayList<>(List.of(shipment)));

        assertThatThrownBy(() -> shippingService.createShipment(1000L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("đã có shipment giao hàng");
    }

    @Test
    @DisplayName("Cập nhật tracking code + ETA cho shipment CREATED")
    void updateShipment_Success_WhenCreated() {
        shipment.setCreatedAt(LocalDateTime.now().minusDays(1));
        when(shipmentRepository.findById(7001L)).thenReturn(Optional.of(shipment));
        when(shipmentRepository.save(any(Shipment.class))).thenAnswer(inv -> inv.getArgument(0));

        ShipmentUpdateRequest request = ShipmentUpdateRequest.builder()
                .trackingCode("EM-TRACK-00001")
                .estimatedDeliveryAt(LocalDateTime.now().plusDays(2))
                .build();

        ShipmentResponse response = shippingService.updateShipment(7001L, request);

        assertThat(response.getTrackingCode()).isEqualTo("EM-TRACK-00001");
        assertThat(response.getEstimatedDeliveryAt()).isNotNull();
    }

    @Test
    @DisplayName("Ném 409 khi cập nhật shipment không còn CREATED")
    void updateShipment_Throws409_WhenNotCreated() {
        shipment.setStatus(ShipmentStatus.SHIPPED);
        when(shipmentRepository.findById(7001L)).thenReturn(Optional.of(shipment));

        ShipmentUpdateRequest request = ShipmentUpdateRequest.builder().trackingCode("EM-X").build();

        assertThatThrownBy(() -> shippingService.updateShipment(7001L, request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("CREATED");
    }

    @Test
    @DisplayName("Ném 422 khi ETA trước thời điểm tạo shipment")
    void updateShipment_Throws422_WhenEtaBeforeCreatedAt() {
        shipment.setCreatedAt(LocalDateTime.now());
        when(shipmentRepository.findById(7001L)).thenReturn(Optional.of(shipment));

        ShipmentUpdateRequest request = ShipmentUpdateRequest.builder()
                .estimatedDeliveryAt(LocalDateTime.now().minusDays(1))
                .build();

        assertThatThrownBy(() -> shippingService.updateShipment(7001L, request))
                .isInstanceOf(UnprocessableEntityException.class)
                .hasMessageContaining("không được trước thời điểm tạo shipment");
    }

    // ==========================================
    // STATE TRANSITIONS
    // ==========================================

    @Test
    @DisplayName("Bàn giao vận chuyển: shipment CREATED → SHIPPED, đơn CONFIRMED → SHIPPING")
    void ship_Success() {
        when(shipmentRepository.findById(7001L)).thenReturn(Optional.of(shipment));
        when(orderRepository.save(any(Order.class))).thenReturn(order);

        ShipmentResponse response = shippingService.ship(7001L, "EM-TRACK-00001");

        assertThat(response.getStatus()).isEqualTo(ShipmentStatus.SHIPPED);
        assertThat(response.getTrackingCode()).isEqualTo("EM-TRACK-00001");
        assertThat(response.getShippedAt()).isNotNull();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SHIPPING);
        assertThat(order.getShippedAt()).isNotNull();
    }

    @Test
    @DisplayName("Ném 422 khi bàn giao mà thiếu tracking code")
    void ship_Throws422_WhenTrackingMissing() {
        when(shipmentRepository.findById(7001L)).thenReturn(Optional.of(shipment));

        assertThatThrownBy(() -> shippingService.ship(7001L, null))
                .isInstanceOf(UnprocessableEntityException.class)
                .hasMessageContaining("Mã vận đơn (tracking code) là bắt buộc");
    }

    @Test
    @DisplayName("Ném 409 khi bàn giao shipment không còn CREATED")
    void ship_Throws409_WhenShipmentNotCreated() {
        shipment.setStatus(ShipmentStatus.SHIPPED);
        when(shipmentRepository.findById(7001L)).thenReturn(Optional.of(shipment));

        assertThatThrownBy(() -> shippingService.ship(7001L, "EM-TRACK-00001"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("CREATED");
    }

    @Test
    @DisplayName("Ném 409 khi đơn chưa CONFIRMED mà bàn giao vận chuyển")
    void ship_Throws409_WhenOrderNotConfirmed() {
        order.setStatus(OrderStatus.PENDING);
        when(shipmentRepository.findById(7001L)).thenReturn(Optional.of(shipment));

        assertThatThrownBy(() -> shippingService.ship(7001L, "EM-TRACK-00001"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Đã xác nhận (CONFIRMED)");
    }

    @Test
    @DisplayName("Xác nhận giao: shipment SHIPPED → DELIVERED, đơn SHIPPING → DELIVERED")
    void deliver_Success() {
        shipment.setStatus(ShipmentStatus.SHIPPED);
        shipment.setShippedAt(LocalDateTime.now().minusDays(1));
        order.setStatus(OrderStatus.SHIPPING);
        order.setShippedAt(shipment.getShippedAt());
        when(shipmentRepository.findById(7001L)).thenReturn(Optional.of(shipment));
        when(orderRepository.save(any(Order.class))).thenReturn(order);

        ShipmentResponse response = shippingService.deliver(7001L);

        assertThat(response.getStatus()).isEqualTo(ShipmentStatus.DELIVERED);
        assertThat(response.getDeliveredAt()).isNotNull();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.DELIVERED);
        assertThat(order.getDeliveredAt()).isNotNull();
    }

    @Test
    @DisplayName("Ném 409 khi xác nhận giao shipment chưa SHIPPED")
    void deliver_Throws409_WhenShipmentNotShipped() {
        when(shipmentRepository.findById(7001L)).thenReturn(Optional.of(shipment));

        assertThatThrownBy(() -> shippingService.deliver(7001L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("SHIPPED");
    }

    @Test
    @DisplayName("Ghi nhận giao thất bại: shipment → DELIVERY_FAILED, đơn → DELIVERY_FAILED")
    void markDeliveryFailed_Success() {
        shipment.setStatus(ShipmentStatus.SHIPPED);
        order.setStatus(OrderStatus.SHIPPING);
        when(shipmentRepository.findById(7001L)).thenReturn(Optional.of(shipment));
        when(orderRepository.save(any(Order.class))).thenReturn(order);

        ShipmentResponse response = shippingService.markDeliveryFailed(7001L);

        assertThat(response.getStatus()).isEqualTo(ShipmentStatus.DELIVERY_FAILED);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.DELIVERY_FAILED);
    }

    @Test
    @DisplayName("Giao lại: shipment DELIVERY_FAILED → SHIPPED, đơn DELIVERY_FAILED → SHIPPING")
    void retry_Success() {
        shipment.setStatus(ShipmentStatus.DELIVERY_FAILED);
        order.setStatus(OrderStatus.DELIVERY_FAILED);
        when(shipmentRepository.findById(7001L)).thenReturn(Optional.of(shipment));
        when(orderRepository.save(any(Order.class))).thenReturn(order);

        ShipmentResponse response = shippingService.retry(7001L, "EM-TRACK-00002");

        assertThat(response.getStatus()).isEqualTo(ShipmentStatus.SHIPPED);
        assertThat(response.getTrackingCode()).isEqualTo("EM-TRACK-00002");
        assertThat(response.getShippedAt()).isNotNull(); // lần bàn giao đầu tiên
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SHIPPING);
        assertThat(order.getShippedAt()).isNotNull();
    }

    @Test
    @DisplayName("Giao lại GIỮ NGUYÊN mốc shippedAt ban đầu (timeline/audit không bị ghi đè)")
    void retry_KeepsOriginalShippedAt() {
        LocalDateTime originalShippedAt = LocalDateTime.now().minusDays(2);
        shipment.setStatus(ShipmentStatus.DELIVERY_FAILED);
        shipment.setShippedAt(originalShippedAt);
        order.setStatus(OrderStatus.DELIVERY_FAILED);
        order.setShippedAt(originalShippedAt);
        when(shipmentRepository.findById(7001L)).thenReturn(Optional.of(shipment));
        when(orderRepository.save(any(Order.class))).thenReturn(order);

        shippingService.retry(7001L, "EM-TRACK-00003");

        assertThat(shipment.getShippedAt()).isEqualTo(originalShippedAt);
        assertThat(order.getShippedAt()).isEqualTo(originalShippedAt);
        assertThat(shipment.getStatus()).isEqualTo(ShipmentStatus.SHIPPED);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SHIPPING);
    }

    @Test
    @DisplayName("Ném 409 khi giao lại shipment chưa DELIVERY_FAILED")
    void retry_Throws409_WhenNotFailed() {
        when(shipmentRepository.findById(7001L)).thenReturn(Optional.of(shipment));

        assertThatThrownBy(() -> shippingService.retry(7001L, "EM-TRACK-00002"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("DELIVERY_FAILED");
    }

    // ==========================================
    // CUSTOMER QUERY
    // ==========================================

    @Test
    @DisplayName("Customer xem shipment của đơn mình")
    void getOrderShipments_Success() {
        when(orderRepository.findById(1000L)).thenReturn(Optional.of(order));
        when(shipmentRepository.findByOrderIdOrderByCreatedAtAsc(1000L)).thenReturn(List.of(shipment));

        List<ShipmentResponse> responses = shippingService.getOrderShipments(1L, 1000L);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getId()).isEqualTo(7001L);
    }

    @Test
    @DisplayName("Ném 403 khi xem shipment của đơn người khác")
    void getOrderShipments_Throws403_WhenNotOwned() {
        User other = User.builder().id(2L).build();
        order.setUser(other);
        when(orderRepository.findById(1000L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> shippingService.getOrderShipments(1L, 1000L))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("không có quyền");
    }

    @Test
    @DisplayName("Ném 404 khi shipment không tồn tại")
    void ship_Throws404_WhenShipmentNotFound() {
        when(shipmentRepository.findById(9999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> shippingService.ship(9999L, "EM-TRACK"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Shipment không tồn tại");
    }
}