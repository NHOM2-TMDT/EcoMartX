package com.ecomart.service.impl;

import com.ecomart.dto.request.AdminCancelOrderRequest;
import com.ecomart.dto.request.CreateOrderRequest;
import com.ecomart.dto.request.UpdatePaymentStatusRequest;
import com.ecomart.dto.response.*;
import com.ecomart.entity.*;
import com.ecomart.entity.enums.*;
import com.ecomart.exception.ConflictException;
import com.ecomart.exception.ForbiddenException;
import com.ecomart.exception.ResourceNotFoundException;
import com.ecomart.exception.UnprocessableEntityException;
import com.ecomart.repository.*;
import com.ecomart.service.OrderService;
import com.ecomart.service.PaymentService;
import com.ecomart.specification.OrderSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import com.ecomart.entity.Policy;
import com.ecomart.entity.enums.PolicyType;
import com.ecomart.service.PolicyService;
import com.ecomart.service.ShippingService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final AddressRepository addressRepository;
    private final UserRepository userRepository;
    private final InventoryRepository inventoryRepository;
    private final PaymentService paymentService;
    private final PolicyService policyService;
    private final ShippingService shippingService;

    @Override
    @Transactional
    public CreateOrderResponse createOrder(Long userId, CreateOrderRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Người dùng không tồn tại với ID: " + userId));

        if (!user.isActive()) {
            throw new ForbiddenException("Tài khoản của bạn đã bị tạm khóa. Không thể thực hiện đặt hàng.");
        }

        Address address = addressRepository.findById(request.getAddressId())
                .orElseThrow(() -> new ResourceNotFoundException("Địa chỉ giao hàng không tồn tại với ID: " + request.getAddressId()));

        if (!address.getUser().getId().equals(userId)) {
            throw new ForbiddenException("Địa chỉ giao hàng không thuộc quyền sở hữu của bạn");
        }

        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new UnprocessableEntityException("Giỏ hàng đang trống, không thể đặt hàng"));

        if (cart.getItems() == null || cart.getItems().isEmpty()) {
            throw new UnprocessableEntityException("Giỏ hàng đang trống, không thể đặt hàng");
        }

        // Xác định danh sách sản phẩm được chọn để mua (Hỗ trợ mua một phần giỏ hàng)
        List<CartItem> itemsToProcess;
        if (request.getCartItemIds() != null && !request.getCartItemIds().isEmpty()) {
            Set<Long> requestedIds = new HashSet<>(request.getCartItemIds());
            Set<Long> userCartItemIds = cart.getItems().stream()
                    .map(CartItem::getId)
                    .collect(Collectors.toSet());

            // Chống IDOR: Xác thực tất cả cartItemIds yêu cầu phải thuộc giỏ hàng của chính user
            boolean hasForeignItem = requestedIds.stream().anyMatch(id -> !userCartItemIds.contains(id));
            if (hasForeignItem) {
                throw new ForbiddenException("Phát hiện sản phẩm không thuộc quyền sở hữu trong giỏ hàng của bạn.");
            }

            itemsToProcess = cart.getItems().stream()
                    .filter(item -> requestedIds.contains(item.getId()))
                    .toList();

            if (itemsToProcess.isEmpty()) {
                throw new UnprocessableEntityException("Không tìm thấy sản phẩm nào được chọn trong giỏ hàng để đặt hàng");
            }
        } else {
            itemsToProcess = cart.getItems();
        }

        // Tối ưu hiệu năng & lock: Chỉ khóa tồn kho đúng các sản phẩm được chọn mua (sắp xếp để tránh Deadlock)
        List<Long> productIds = itemsToProcess.stream()
                .map(item -> item.getProduct().getId())
                .distinct()
                .sorted()
                .toList();

        List<Inventory> lockedInventories = inventoryRepository.findAllByProductIdsWithLock(productIds);
        Map<Long, Inventory> inventoryMap = lockedInventories.stream()
                .collect(Collectors.toMap(inv -> inv.getProduct().getId(), Function.identity()));

        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (CartItem cartItem : itemsToProcess) {
            Product product = cartItem.getProduct();
            if (!product.isVisible()
                    || (product.getCategory() != null && !product.getCategory().isActive())
                    || (product.getBrand() != null && !product.getBrand().isActive())) {
                throw new UnprocessableEntityException("Sản phẩm '" + product.getName() + "' tạm thời không khả dụng để đặt hàng do bị ẩn hoặc danh mục/thương hiệu đã bị tạm khóa");
            }

            Inventory inventory = inventoryMap.get(product.getId());
            if (inventory == null) {
                throw new UnprocessableEntityException("Không tìm thấy thông tin tồn kho của sản phẩm: " + product.getName());
            }

            if (inventory.getQuantity() < cartItem.getQuantity()) {
                throw new UnprocessableEntityException("Sản phẩm '" + product.getName() + "' không đủ tồn kho (còn " + inventory.getQuantity() + ", yêu cầu " + cartItem.getQuantity() + ")");
            }

            // Decrement inventory stock
            inventory.setQuantity(inventory.getQuantity() - cartItem.getQuantity());

            BigDecimal unitPrice = product.getSellingPrice();
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            totalAmount = totalAmount.add(lineTotal);

            OrderItem orderItem = OrderItem.builder()
                    .product(product)
                    .productName(product.getName())
                    .unitPrice(unitPrice)
                    .quantity(cartItem.getQuantity())
                    .lineTotal(lineTotal)
                    .build();

            orderItems.add(orderItem);
        }

        inventoryRepository.saveAll(lockedInventories);

        String deliveryAddress = formatDeliveryAddress(address);
        String orderCode = generateOrderCode();

        Order order = Order.builder()
                .user(user)
                .orderCode(orderCode)
                .status(OrderStatus.PENDING)
                .paymentMethod(request.getPaymentMethod())
                .paymentStatus(PaymentStatus.UNPAID)
                .totalAmount(totalAmount)
                .recipientName(address.getRecipientName())
                .recipientPhone(address.getRecipientPhone())
                .deliveryAddress(deliveryAddress)
                .orderedAt(LocalDateTime.now())
                .build();

        Order savedOrder = orderRepository.save(order);

        for (OrderItem item : orderItems) {
            item.setOrder(savedOrder);
        }
        orderItemRepository.saveAll(orderItems);
        savedOrder.setItems(orderItems);

        // Xóa giỏ hàng có chọn lọc: Chỉ xóa những món đã được đặt, giữ nguyên các món còn lại
        if (request.getCartItemIds() != null && !request.getCartItemIds().isEmpty()) {
            cartItemRepository.deleteAll(itemsToProcess);
            cart.getItems().removeAll(itemsToProcess);
        } else {
            cartItemRepository.deleteAllByCartId(cart.getId());
            cart.getItems().clear();
        }

        // Handle online payment gateway transaction URL
        String paymentUrl = null;
        if (request.getPaymentMethod() != PaymentMethod.COD) {
            String paymentRef = generatePaymentRef(orderCode);
            PaymentGateway gateway = request.getPaymentMethod() == PaymentMethod.VNPAY ? PaymentGateway.VNPAY : PaymentGateway.SEPAY;

            PaymentTransaction transaction = PaymentTransaction.builder()
                    .order(savedOrder)
                    .paymentRef(paymentRef)
                    .gateway(gateway)
                    .amount(totalAmount)
                    .status(PaymentTransactionStatus.PENDING)
                    .build();
            PaymentTransaction savedTx = paymentTransactionRepository.save(transaction);
            savedOrder.getPaymentTransactions().add(savedTx);

            if (gateway == PaymentGateway.VNPAY) {
                paymentUrl = paymentService.createVNPayPaymentUrl(savedOrder, paymentRef, null);
            } else {
                paymentUrl = paymentService.createSePayQrUrl(savedOrder, paymentRef);
            }
        }

        return CreateOrderResponse.builder()
                .order(mapToOrderResponse(savedOrder))
                .paymentUrl(paymentUrl)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> getCustomerOrders(Long userId, OrderStatus status, int page, int pageSize) {
        Pageable pageable = PageRequest.of(Math.max(0, page - 1), pageSize, Sort.by(Sort.Direction.DESC, "orderedAt"));
        Page<Order> orderPage;

        if (status != null) {
            orderPage = orderRepository.findByUserIdAndStatus(userId, status, pageable);
        } else {
            orderPage = orderRepository.findByUserId(userId, pageable);
        }

        List<OrderResponse> items = orderPage.getContent().stream()
                .map(this::mapToOrderResponse)
                .toList();

        return PageResponse.from(items, orderPage);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getCustomerOrderDetail(Long userId, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại với ID: " + orderId));

        if (!order.getUser().getId().equals(userId)) {
            throw new ForbiddenException("Bạn không có quyền truy cập đơn hàng này");
        }

        if (!order.getUser().isActive()) {
            throw new ForbiddenException("Tài khoản của bạn đã bị khóa.");
        }

        return mapToOrderResponse(order);
    }

    @Override
    @Transactional
    public OrderResponse cancelCustomerOrder(Long userId, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại với ID: " + orderId));

        if (!order.getUser().getId().equals(userId)) {
            throw new ForbiddenException("Bạn không có quyền thao tác trên đơn hàng này");
        }

        if (!order.getUser().isActive()) {
            throw new ForbiddenException("Tài khoản của bạn đã bị khóa.");
        }

        if (order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.CONFIRMED) {
            throw new ConflictException("Chỉ có thể hủy đơn hàng khi đang ở trạng thái Chờ xác nhận (PENDING) hoặc Đã xác nhận (CONFIRMED)");
        }

        if (order.getStatus() == OrderStatus.CONFIRMED) {
            ShippingOrderResponse forwardShipment = shippingService.getForwardShippingByOrderId(order.getId());
            if (forwardShipment != null && forwardShipment.getStatus() != ShippingStatus.READY_TO_PICK) {
                throw new ConflictException("Đơn hàng đã được bàn giao cho đơn vị vận chuyển, không thể hủy.");
            }
        }

        // Restore inventory stock
        restoreInventoryStock(order);

        order.setStatus(OrderStatus.CANCELLED);
        order.setCancellationReason("Khách hàng hủy đơn");
        order.setCancelledAt(LocalDateTime.now());

        Order savedOrder = orderRepository.save(order);

        // Cancel forward shipping order
        try {
            shippingService.cancelForwardShipping(order.getId(), "Khách hàng hủy đơn");
        } catch (Exception e) {
            log.error("Lỗi khi hủy vận đơn cho đơn hàng {}: {}", order.getOrderCode(), e.getMessage());
        }

        return mapToOrderResponse(savedOrder);
    }

    @Override
    @Transactional
    public CreateOrderResponse retryPayment(Long userId, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại với ID: " + orderId));

        if (!order.getUser().getId().equals(userId)) {
            throw new ForbiddenException("Bạn không có quyền thao tác trên đơn hàng này");
        }

        if (!order.getUser().isActive()) {
            throw new ForbiddenException("Tài khoản của bạn đã bị khóa. Không thể thực hiện thanh toán.");
        }

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new ConflictException("Chỉ có thể thanh toán lại cho đơn hàng đang Chờ xác nhận (PENDING)");
        }

        if (order.getPaymentMethod() == PaymentMethod.COD) {
            throw new ConflictException("Đơn hàng thanh toán COD không thể thực hiện thanh toán trực tuyến");
        }

        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new ConflictException("Đơn hàng này đã được thanh toán thành công");
        }

        String paymentRef = generatePaymentRef(order.getOrderCode());
        PaymentGateway gateway = order.getPaymentMethod() == PaymentMethod.VNPAY ? PaymentGateway.VNPAY : PaymentGateway.SEPAY;

        PaymentTransaction transaction = PaymentTransaction.builder()
                .order(order)
                .paymentRef(paymentRef)
                .gateway(gateway)
                .amount(order.getTotalAmount())
                .status(PaymentTransactionStatus.PENDING)
                .build();
        PaymentTransaction savedTx = paymentTransactionRepository.save(transaction);
        order.getPaymentTransactions().add(savedTx);

        String paymentUrl;
        if (gateway == PaymentGateway.VNPAY) {
            paymentUrl = paymentService.createVNPayPaymentUrl(order, paymentRef, null);
        } else {
            paymentUrl = paymentService.createSePayQrUrl(order, paymentRef);
        }

        return CreateOrderResponse.builder()
                .order(mapToOrderResponse(order))
                .paymentUrl(paymentUrl)
                .build();
    }

    // ==========================================
    // ADMIN OPERATIONS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> getAdminOrders(
            int page,
            int pageSize,
            String keyword,
            OrderStatus status,
            PaymentStatus paymentStatus,
            PaymentMethod paymentMethod,
            LocalDate fromDate,
            LocalDate toDate
    ) {
        Pageable pageable = PageRequest.of(Math.max(0, page - 1), pageSize, Sort.by(Sort.Direction.DESC, "orderedAt"));
        Specification<Order> spec = OrderSpecification.filterAdminOrders(keyword, status, paymentStatus, paymentMethod, fromDate, toDate);

        Page<Order> orderPage = orderRepository.findAll(spec, pageable);
        List<OrderResponse> items = orderPage.getContent().stream()
                .map(this::mapToOrderResponse)
                .toList();

        return PageResponse.from(items, orderPage);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getAdminOrderDetail(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại với ID: " + orderId));
        return mapToOrderResponse(order);
    }

    @Override
    @Transactional
    public OrderResponse confirmOrder(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại với ID: " + orderId));

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new ConflictException("Chỉ có thể xác nhận đơn hàng đang ở trạng thái Chờ xác nhận (PENDING)");
        }

        if (order.getPaymentMethod() != PaymentMethod.COD && order.getPaymentStatus() != PaymentStatus.PAID) {
            throw new ConflictException("Đơn hàng thanh toán online chưa thanh toán (PAID), không thể xác nhận");
        }

        order.setStatus(OrderStatus.CONFIRMED);
        order.setConfirmedAt(LocalDateTime.now());

        Order savedOrder = orderRepository.save(order);

        // Auto-create forward shipping order
        try {
            shippingService.createForwardShipping(savedOrder);
        } catch (Exception e) {
            // Log shipping creation error but do not block order confirmation
        }

        return mapToOrderResponse(savedOrder);
    }

    @Override
    @Transactional
    public OrderResponse cancelAdminOrder(Long orderId, AdminCancelOrderRequest request) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại với ID: " + orderId));

        if (order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.CONFIRMED) {
            throw new ConflictException("Không thể hủy đơn hàng ở trạng thái: " + order.getStatus());
        }

        // Restore inventory stock
        restoreInventoryStock(order);

        order.setStatus(OrderStatus.CANCELLED);
        order.setCancellationReason(request.getCancellationReason());
        order.setCancelledAt(LocalDateTime.now());

        Order savedOrder = orderRepository.save(order);

        // Cancel forward shipping order
        try {
            shippingService.cancelForwardShipping(savedOrder.getId(), "Quản trị viên hủy đơn: " + request.getCancellationReason());
        } catch (Exception e) {
            log.error("Lỗi khi hủy vận đơn cho đơn hàng {}: {}", savedOrder.getOrderCode(), e.getMessage());
        }

        return mapToOrderResponse(savedOrder);
    }

    @Override
    @Transactional
    public OrderResponse completeOrder(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại với ID: " + orderId));

        if (order.getStatus() != OrderStatus.CONFIRMED) {
            throw new ConflictException("Chỉ có thể hoàn thành đơn hàng đang ở trạng thái Đã xác nhận (CONFIRMED)");
        }

        order.setStatus(OrderStatus.COMPLETED);
        order.setCompletedAt(LocalDateTime.now());

        if (order.getPaymentMethod() == PaymentMethod.COD) {
            order.setPaymentStatus(PaymentStatus.PAID);
            order.setPaidAt(LocalDateTime.now());
        }

        // Calculate return and warranty eligibility based on policies
        if (order.getItems() != null) {
            for (OrderItem item : order.getItems()) {
                Long productId = item.getProduct() != null ? item.getProduct().getId() : null;
                Long categoryId = (item.getProduct() != null && item.getProduct().getCategory() != null)
                        ? item.getProduct().getCategory().getId()
                        : null;

                Policy returnPolicy = policyService != null ? policyService.resolvePolicy(productId, categoryId, PolicyType.RETURN) : null;
                Policy warrantyPolicy = policyService != null ? policyService.resolvePolicy(productId, categoryId, PolicyType.WARRANTY) : null;

                int returnDays = returnPolicy != null ? returnPolicy.getDurationDays() : 7;
                int warrantyDays = warrantyPolicy != null ? warrantyPolicy.getDurationDays() : 180;

                item.setReturnEligibleUntil(order.getCompletedAt().plusDays(returnDays));
                item.setWarrantyEligibleUntil(order.getCompletedAt().plusDays(warrantyDays));
                item.setReturnStatus("NONE");
            }
        }

        Order savedOrder = orderRepository.save(order);

        return mapToOrderResponse(savedOrder);
    }

    @Override
    @Transactional
    public OrderResponse updatePaymentStatus(Long orderId, UpdatePaymentStatusRequest request) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại với ID: " + orderId));

        if (request.getPaymentStatus() != PaymentStatus.REFUNDED && request.getPaymentStatus() != PaymentStatus.PARTIALLY_REFUNDED) {
            throw new ConflictException("Chỉ hỗ trợ cập nhật trạng thái thanh toán thành REFUNDED hoặc PARTIALLY_REFUNDED");
        }

        if (order.getStatus() != OrderStatus.CANCELLED) {
            throw new ConflictException("Chỉ có thể hoàn tiền cho đơn hàng đã Hủy (CANCELLED)");
        }

        if (order.getPaymentMethod() == PaymentMethod.COD) {
            throw new ConflictException("Không áp dụng hoàn tiền hệ thống cho đơn hàng COD");
        }

        if (order.getPaymentStatus() != PaymentStatus.PAID && order.getPaymentStatus() != PaymentStatus.PARTIALLY_REFUNDED) {
            throw new ConflictException("Chỉ có thể hoàn tiền cho đơn hàng đã thanh toán trước đó (PAID)");
        }

        order.setPaymentStatus(request.getPaymentStatus());
        Order savedOrder = orderRepository.save(order);
        return mapToOrderResponse(savedOrder);
    }

    @Override
    @Transactional
    public OrderResponse approvePayment(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại với ID: " + orderId));

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new ConflictException("Không thể xác nhận thanh toán cho đơn hàng đã bị Hủy");
        }

        if (order.getPaymentMethod() == PaymentMethod.COD) {
            throw new ConflictException("Đơn hàng COD chỉ được ghi nhận thanh toán khi giao hàng thành công (COMPLETED)");
        }

        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new ConflictException("Đơn hàng đã ở trạng thái Đã thanh toán (PAID)");
        }

        order.setPaymentStatus(PaymentStatus.PAID);
        order.setPaidAt(LocalDateTime.now());

        Order savedOrder = orderRepository.save(order);

        // Update pending payment transaction if any
        paymentTransactionRepository.findFirstByOrderIdOrderByCreatedAtDesc(order.getId())
                .ifPresent(tx -> {
                    if (tx.getStatus() == PaymentTransactionStatus.PENDING) {
                        tx.setStatus(PaymentTransactionStatus.SUCCESS);
                        tx.setGatewayTransactionNo("ADMIN-APPROVED-" + System.currentTimeMillis());
                        tx.setRawResponse("{\"adminApproved\":true,\"timestamp\":\"" + LocalDateTime.now() + "\"}");
                        paymentTransactionRepository.save(tx);
                    }
                });

        return mapToOrderResponse(savedOrder);
    }

    private void restoreInventoryStock(Order order) {
        if (order.getItems() != null) {
            for (OrderItem item : order.getItems()) {
                if (item.getProduct() != null && item.getProduct().getId() != null) {
                    inventoryRepository.incrementStock(item.getProduct().getId(), item.getQuantity());
                }
            }
        }
    }

    private String generateOrderCode() {
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String randomPart = UUID.randomUUID().toString().substring(0, 5).toUpperCase();
        return "EM-" + datePart + "-" + randomPart;
    }

    private String generatePaymentRef(String orderCode) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        return orderCode + "-P" + suffix;
    }

    private String formatDeliveryAddress(Address address) {
        return address.getAddressDetail() + ", " + address.getWard() + ", " + address.getDistrict() + ", " + address.getProvince();
    }

    private OrderResponse mapToOrderResponse(Order order) {
        List<OrderItemResponse> itemResponses = new ArrayList<>();
        if (order.getItems() != null) {
            for (OrderItem item : order.getItems()) {
                String primaryImageUrl = getPrimaryImageUrl(item.getProduct());
                itemResponses.add(OrderItemResponse.builder()
                        .id(item.getId())
                        .productId(item.getProduct().getId())
                        .productName(item.getProductName())
                        .productImageUrl(primaryImageUrl)
                        .unitPrice(item.getUnitPrice())
                        .quantity(item.getQuantity())
                        .lineTotal(item.getLineTotal())
                        .returnStatus(item.getReturnStatus())
                        .build());
            }
        }

        List<PaymentTransactionResponse> txResponses = new ArrayList<>();
        if (order.getPaymentTransactions() != null) {
            for (PaymentTransaction tx : order.getPaymentTransactions()) {
                txResponses.add(PaymentTransactionResponse.builder()
                        .id(tx.getId())
                        .paymentRef(tx.getPaymentRef())
                        .gateway(tx.getGateway() != null ? tx.getGateway().name() : null)
                        .amount(tx.getAmount())
                        .gatewayTransactionNo(tx.getGatewayTransactionNo())
                        .status(tx.getStatus() != null ? tx.getStatus().name() : null)
                        .createdAt(tx.getCreatedAt())
                        .build());
            }
        }

        ShippingOrderResponse shippingOrder = null;
        try {
            shippingOrder = shippingService.getForwardShippingByOrderId(order.getId());
        } catch (Exception ignored) {
        }

        return OrderResponse.builder()
                .id(order.getId())
                .orderCode(order.getOrderCode())
                .status(order.getStatus())
                .paymentMethod(order.getPaymentMethod())
                .paymentStatus(order.getPaymentStatus())
                .totalAmount(order.getTotalAmount())
                .recipientName(order.getRecipientName())
                .recipientPhone(order.getRecipientPhone())
                .deliveryAddress(order.getDeliveryAddress())
                .cancellationReason(order.getCancellationReason())
                .orderedAt(order.getOrderedAt())
                .confirmedAt(order.getConfirmedAt())
                .completedAt(order.getCompletedAt())
                .cancelledAt(order.getCancelledAt())
                .paidAt(order.getPaidAt())
                .items(itemResponses)
                .paymentTransactions(txResponses)
                .shippingOrder(shippingOrder)
                .build();
    }

    private String getPrimaryImageUrl(Product product) {
        if (product == null || product.getImages() == null || product.getImages().isEmpty()) {
            return null;
        }
        return product.getImages().stream()
                .filter(ProductImage::isPrimary)
                .findFirst()
                .map(ProductImage::getImageUrl)
                .orElseGet(() -> product.getImages().get(0).getImageUrl());
    }
}
