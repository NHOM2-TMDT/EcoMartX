package com.ecomart.service.impl;

import com.ecomart.dto.request.ShipmentUpdateRequest;
import com.ecomart.dto.response.ShipmentResponse;
import com.ecomart.dto.response.ShippingQuoteResponse;
import com.ecomart.entity.Address;
import com.ecomart.entity.Cart;
import com.ecomart.entity.CartItem;
import com.ecomart.entity.Order;
import com.ecomart.entity.Shipment;
import com.ecomart.entity.enums.OrderStatus;
import com.ecomart.entity.enums.ShipmentStatus;
import com.ecomart.entity.enums.ShipmentType;
import com.ecomart.repository.AddressRepository;
import com.ecomart.repository.CartRepository;
import com.ecomart.repository.OrderRepository;
import com.ecomart.repository.ShipmentRepository;
import com.ecomart.service.ShippingService;
import com.ecomart.service.shipping.ShippingProviderAdapter;
import com.ecomart.service.shipping.ShippingQuote;
import com.ecomart.service.shipping.ShippingQuoteRequest;
import com.ecomart.exception.ConflictException;
import com.ecomart.exception.ForbiddenException;
import com.ecomart.exception.ResourceNotFoundException;
import com.ecomart.exception.UnprocessableEntityException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ShippingServiceImpl implements ShippingService {

    private final AddressRepository addressRepository;
    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;
    private final ShipmentRepository shipmentRepository;
    private final ShippingProviderAdapter shippingProviderAdapter;

    // ==========================================
    // CUSTOMER
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public ShippingQuoteResponse quoteForUser(Long userId, Long addressId) {
        Address address = addressRepository.findById(addressId)
                .orElseThrow(() -> new ResourceNotFoundException("Địa chỉ giao hàng không tồn tại với ID: " + addressId));

        if (!address.getUser().getId().equals(userId)) {
            throw new ForbiddenException("Địa chỉ giao hàng không thuộc quyền sở hữu của bạn");
        }

        BigDecimal subtotal = calculateCartSubtotal(userId);
        ShippingQuote quote = shippingProviderAdapter.quote(new ShippingQuoteRequest(address.getProvince(), subtotal));

        return ShippingQuoteResponse.builder()
                .provider(quote.provider())
                .shippingFee(quote.shippingFee())
                .estimatedDeliveryAt(quote.estimatedDeliveryAt())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShipmentResponse> getOrderShipments(Long userId, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại với ID: " + orderId));

        if (!order.getUser().getId().equals(userId)) {
            throw new ForbiddenException("Bạn không có quyền truy cập đơn hàng này");
        }

        return shipmentRepository.findByOrderIdOrderByCreatedAtAsc(orderId).stream()
                .map(this::mapToShipmentResponse)
                .toList();
    }

    // ==========================================
    // ADMIN / MANAGER OPERATIONS
    // ==========================================

    @Override
    @Transactional
    public ShipmentResponse createShipment(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại với ID: " + orderId));

        if (order.getStatus() != OrderStatus.CONFIRMED) {
            throw new ConflictException("Chỉ có thể tạo shipment cho đơn hàng Đã xác nhận (CONFIRMED)");
        }

        boolean hasDeliveryShipment = shipmentRepository.findByOrderId(orderId).stream()
                .anyMatch(s -> s.getShipmentType() == ShipmentType.DELIVERY);
        if (hasDeliveryShipment) {
            throw new ConflictException("Đơn hàng đã có shipment giao hàng");
        }

        ShippingQuote quote = shippingProviderAdapter.quote(
                new ShippingQuoteRequest(null, order.getSubtotalAmount()));

        Shipment shipment = Shipment.builder()
                .order(order)
                .shipmentType(ShipmentType.DELIVERY)
                .provider(quote.provider())
                .shippingFee(quote.shippingFee())
                .status(ShipmentStatus.CREATED)
                .estimatedDeliveryAt(quote.estimatedDeliveryAt())
                .build();
        Shipment saved = shipmentRepository.save(shipment);

        if (order.getEstimatedDeliveryAt() == null) {
            order.setEstimatedDeliveryAt(quote.estimatedDeliveryAt());
            orderRepository.save(order);
        }

        return mapToShipmentResponse(saved);
    }

    @Override
    @Transactional
    public ShipmentResponse updateShipment(Long shipmentId, ShipmentUpdateRequest request) {
        Shipment shipment = findShipment(shipmentId);

        if (shipment.getStatus() != ShipmentStatus.CREATED) {
            throw new ConflictException("Chỉ có thể cập nhật shipment ở trạng thái Đã tạo (CREATED)");
        }

        if (request.getTrackingCode() != null) {
            shipment.setTrackingCode(request.getTrackingCode().trim());
        }
        if (request.getProvider() != null) {
            shipment.setProvider(request.getProvider());
        }
        if (request.getEstimatedDeliveryAt() != null) {
            if (request.getEstimatedDeliveryAt().isBefore(shipment.getCreatedAt())) {
                throw new UnprocessableEntityException("Ngày giao dự kiến không được trước thời điểm tạo shipment");
            }
            shipment.setEstimatedDeliveryAt(request.getEstimatedDeliveryAt());
        }

        return mapToShipmentResponse(shipmentRepository.save(shipment));
    }

    @Override
    @Transactional
    public ShipmentResponse ship(Long shipmentId, String trackingCode) {
        Shipment shipment = findShipment(shipmentId);

        if (shipment.getStatus() != ShipmentStatus.CREATED) {
            throw new ConflictException("Chỉ có thể bàn giao shipment ở trạng thái Đã tạo (CREATED)");
        }

        Order order = shipment.getOrder();
        if (order.getStatus() != OrderStatus.CONFIRMED) {
            throw new ConflictException("Đơn hàng phải ở trạng thái Đã xác nhận (CONFIRMED) trước khi bàn giao vận chuyển");
        }

        String code = trackingCode != null && !trackingCode.isBlank()
                ? trackingCode.trim()
                : shipment.getTrackingCode();
        if (code == null || code.isBlank()) {
            throw new UnprocessableEntityException("Mã vận đơn (tracking code) là bắt buộc khi bàn giao vận chuyển");
        }

        LocalDateTime now = LocalDateTime.now();
        shipment.setTrackingCode(code);
        shipment.setStatus(ShipmentStatus.SHIPPED);
        shipment.setShippedAt(now);
        shipmentRepository.save(shipment);

        order.setStatus(OrderStatus.SHIPPING);
        order.setShippedAt(now);
        order.setEstimatedDeliveryAt(shipment.getEstimatedDeliveryAt());
        orderRepository.save(order);

        return mapToShipmentResponse(shipment);
    }

    @Override
    @Transactional
    public ShipmentResponse deliver(Long shipmentId) {
        Shipment shipment = findShipment(shipmentId);

        if (shipment.getStatus() != ShipmentStatus.SHIPPED) {
            throw new ConflictException("Chỉ có thể xác nhận giao cho shipment ở trạng thái Đang giao (SHIPPED)");
        }

        Order order = shipment.getOrder();
        if (order.getStatus() != OrderStatus.SHIPPING) {
            throw new ConflictException("Đơn hàng phải ở trạng thái Đang giao hàng (SHIPPING) để xác nhận đã giao");
        }

        LocalDateTime now = LocalDateTime.now();
        if (shipment.getShippedAt() != null && now.isBefore(shipment.getShippedAt())) {
            throw new UnprocessableEntityException("Thời điểm giao hàng không được trước thời điểm bàn giao vận chuyển");
        }

        shipment.setStatus(ShipmentStatus.DELIVERED);
        shipment.setDeliveredAt(now);
        shipmentRepository.save(shipment);

        order.setStatus(OrderStatus.DELIVERED);
        order.setDeliveredAt(now);
        orderRepository.save(order);

        return mapToShipmentResponse(shipment);
    }

    @Override
    @Transactional
    public ShipmentResponse markDeliveryFailed(Long shipmentId) {
        Shipment shipment = findShipment(shipmentId);

        if (shipment.getStatus() != ShipmentStatus.SHIPPED) {
            throw new ConflictException("Chỉ có thể ghi nhận thất bại cho shipment ở trạng thái Đang giao (SHIPPED)");
        }

        Order order = shipment.getOrder();
        if (order.getStatus() != OrderStatus.SHIPPING) {
            throw new ConflictException("Đơn hàng phải ở trạng thái Đang giao hàng (SHIPPING) để ghi nhận giao thất bại");
        }

        shipment.setStatus(ShipmentStatus.DELIVERY_FAILED);
        shipmentRepository.save(shipment);

        order.setStatus(OrderStatus.DELIVERY_FAILED);
        orderRepository.save(order);

        return mapToShipmentResponse(shipment);
    }

    @Override
    @Transactional
    public ShipmentResponse retry(Long shipmentId, String trackingCode) {
        Shipment shipment = findShipment(shipmentId);

        if (shipment.getStatus() != ShipmentStatus.DELIVERY_FAILED) {
            throw new ConflictException("Chỉ có thể giao lại shipment ở trạng thái Giao thất bại (DELIVERY_FAILED)");
        }

        Order order = shipment.getOrder();
        if (order.getStatus() != OrderStatus.DELIVERY_FAILED) {
            throw new ConflictException("Đơn hàng phải ở trạng thái Giao thất bại (DELIVERY_FAILED) để giao lại");
        }

        String code = trackingCode != null && !trackingCode.isBlank()
                ? trackingCode.trim()
                : shipment.getTrackingCode();
        if (code == null || code.isBlank()) {
            throw new UnprocessableEntityException("Mã vận đơn (tracking code) là bắt buộc khi giao lại");
        }

        LocalDateTime now = LocalDateTime.now();
        shipment.setTrackingCode(code);
        shipment.setStatus(ShipmentStatus.SHIPPED);
        // GIỮ mốc bàn giao đầu tiên (timeline/audit): giao lại chỉ cập nhật
        // tracking code, không ghi đè shipped_at đã có (P1 fix).
        if (shipment.getShippedAt() == null) {
            shipment.setShippedAt(now);
        }
        shipmentRepository.save(shipment);

        order.setStatus(OrderStatus.SHIPPING);
        if (order.getShippedAt() == null) {
            order.setShippedAt(now);
        }
        orderRepository.save(order);

        return mapToShipmentResponse(shipment);
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private BigDecimal calculateCartSubtotal(Long userId) {
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new UnprocessableEntityException("Giỏ hàng đang trống, không thể tính phí giao hàng"));

        if (cart.getItems() == null || cart.getItems().isEmpty()) {
            throw new UnprocessableEntityException("Giỏ hàng đang trống, không thể tính phí giao hàng");
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem item : cart.getItems()) {
            subtotal = subtotal.add(item.getProduct().getSellingPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
        }
        return subtotal;
    }

    private Shipment findShipment(Long shipmentId) {
        return shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment không tồn tại với ID: " + shipmentId));
    }

    private ShipmentResponse mapToShipmentResponse(Shipment shipment) {
        return ShipmentResponse.builder()
                .id(shipment.getId())
                .orderId(shipment.getOrder().getId())
                .shipmentType(shipment.getShipmentType())
                .provider(shipment.getProvider())
                .trackingCode(shipment.getTrackingCode())
                .shippingFee(shipment.getShippingFee())
                .status(shipment.getStatus())
                .estimatedDeliveryAt(shipment.getEstimatedDeliveryAt())
                .shippedAt(shipment.getShippedAt())
                .deliveredAt(shipment.getDeliveredAt())
                .createdAt(shipment.getCreatedAt())
                .build();
    }
}