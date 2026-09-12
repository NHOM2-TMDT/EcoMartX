package com.ecomart.service;

import com.ecomart.dto.request.UpdateShippingStatusRequest;
import com.ecomart.dto.response.ShippingOrderResponse;
import com.ecomart.entity.*;
import com.ecomart.entity.enums.*;
import com.ecomart.repository.ReturnRequestRepository;
import com.ecomart.repository.ShippingLogRepository;
import com.ecomart.repository.ShippingOrderRepository;
import com.ecomart.service.impl.ShippingServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShippingServiceTest {

    @Mock
    private ShippingOrderRepository shippingOrderRepository;
    @Mock
    private ShippingLogRepository shippingLogRepository;
    @Mock
    private ReturnRequestRepository returnRequestRepository;
    @Mock
    private com.ecomart.repository.OrderRepository orderRepository;
    @Mock
    private com.ecomart.repository.InventoryRepository inventoryRepository;
    @Mock
    private PolicyService policyService;

    @InjectMocks
    private ShippingServiceImpl shippingService;

    private Order order;
    private ReturnRequest returnRequest;

    @BeforeEach
    void setUp() {
        order = Order.builder()
                .id(1L)
                .orderCode("EM-20260910-001")
                .recipientName("Trần Văn B")
                .recipientPhone("0912345678")
                .deliveryAddress("123 Lê Lợi, Quận 1, TP. Hồ Chí Minh")
                .paymentMethod(PaymentMethod.COD)
                .paymentStatus(PaymentStatus.UNPAID)
                .totalAmount(BigDecimal.valueOf(250000))
                .build();

        returnRequest = ReturnRequest.builder()
                .id(10L)
                .requestCode("RET-20260910-001")
                .order(order)
                .pickupContactName("Trần Văn B")
                .pickupContactPhone("0912345678")
                .pickupAddress("123 Lê Lợi, Quận 1, TP. Hồ Chí Minh")
                .status(ReturnRequestStatus.APPROVED)
                .build();
    }

    @Test
    void calculateShippingFee_ShouldReturnCorrectRate() {
        // Intramural TP.HCM
        BigDecimal intramural = shippingService.calculateShippingFee("TP. Hồ Chí Minh", "Hồ Chí Minh", BigDecimal.valueOf(1.0), ShippingType.FORWARD);
        assertThat(intramural).isEqualByComparingTo(BigDecimal.valueOf(22000));

        // Interprovincial
        BigDecimal interprovincial = shippingService.calculateShippingFee("Hà Nội", "Hồ Chí Minh", BigDecimal.valueOf(1.0), ShippingType.FORWARD);
        assertThat(interprovincial).isEqualByComparingTo(BigDecimal.valueOf(35000));

        // Overweight (3kg)
        BigDecimal overweight = shippingService.calculateShippingFee("Hà Nội", "Hồ Chí Minh", BigDecimal.valueOf(3.0), ShippingType.FORWARD);
        assertThat(overweight).isEqualByComparingTo(BigDecimal.valueOf(40000));
    }

    @Test
    void createForwardShipping_ShouldGenerateShippingOrderAndInitialLog() {
        when(shippingOrderRepository.save(any(ShippingOrder.class))).thenAnswer(inv -> {
            ShippingOrder so = inv.getArgument(0);
            so.setId(101L);
            so.setLogs(new ArrayList<>());
            return so;
        });

        ShippingOrderResponse response = shippingService.createForwardShipping(order);

        assertThat(response).isNotNull();
        assertThat(response.getTrackingNumber()).startsWith("ECO-SHIP-");
        assertThat(response.getShippingType()).isEqualTo(ShippingType.FORWARD);
        assertThat(response.getStatus()).isEqualTo(ShippingStatus.READY_TO_PICK);
        verify(shippingLogRepository, times(1)).save(any(ShippingLog.class));
    }

    @Test
    void createReverseShipping_ShouldGenerateReverseShippingOrder() {
        when(shippingOrderRepository.save(any(ShippingOrder.class))).thenAnswer(inv -> {
            ShippingOrder so = inv.getArgument(0);
            so.setId(201L);
            so.setLogs(new ArrayList<>());
            return so;
        });

        ShippingOrderResponse response = shippingService.createReverseShipping(returnRequest);

        assertThat(response).isNotNull();
        assertThat(response.getTrackingNumber()).startsWith("ECO-RET-");
        assertThat(response.getShippingType()).isEqualTo(ShippingType.REVERSE);
        assertThat(response.getStatus()).isEqualTo(ShippingStatus.READY_TO_PICK);
        verify(shippingLogRepository, times(1)).save(any(ShippingLog.class));
    }

    @Test
    void updateShippingStatus_ShouldSyncReturnRequestStatus_WhenReverseDelivered() {
        ShippingOrder shippingOrder = ShippingOrder.builder()
                .id(301L)
                .trackingNumber("ECO-RET-12345")
                .shippingType(ShippingType.REVERSE)
                .status(ShippingStatus.DELIVERING)
                .returnRequest(returnRequest)
                .logs(new ArrayList<>())
                .build();
        returnRequest.setStatus(ReturnRequestStatus.RETURNING);

        when(shippingOrderRepository.findByTrackingNumber("ECO-RET-12345")).thenReturn(Optional.of(shippingOrder));
        when(shippingOrderRepository.save(any(ShippingOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateShippingStatusRequest request = UpdateShippingStatusRequest.builder()
                .status(ShippingStatus.DELIVERED)
                .location("Kho Tổng EcoMart")
                .note("Đã nhận hàng tại kho")
                .build();

        ShippingOrderResponse response = shippingService.updateShippingStatus("ECO-RET-12345", request);

        assertThat(response).isNotNull();
        assertThat(response.getStatus()).isEqualTo(ShippingStatus.DELIVERED);
        assertThat(returnRequest.getStatus()).isEqualTo(ReturnRequestStatus.QC_INSPECTING);
        verify(returnRequestRepository, times(1)).save(returnRequest);
    }

    @Test
    void updateShippingStatus_ShouldAutoCompleteOrder_WhenForwardDelivered() {
        order.setStatus(OrderStatus.CONFIRMED);
        order.setItems(new ArrayList<>());

        ShippingOrder shippingOrder = ShippingOrder.builder()
                .id(401L)
                .trackingNumber("ECO-SHIP-99999")
                .shippingType(ShippingType.FORWARD)
                .status(ShippingStatus.ARRIVED_AT_LOCAL_HUB)
                .order(order)
                .logs(new ArrayList<>())
                .build();

        when(shippingOrderRepository.findByTrackingNumber("ECO-SHIP-99999")).thenReturn(Optional.of(shippingOrder));
        when(shippingOrderRepository.save(any(ShippingOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateShippingStatusRequest request = UpdateShippingStatusRequest.builder()
                .status(ShippingStatus.DELIVERED)
                .build();

        ShippingOrderResponse response = shippingService.updateShippingStatus("ECO-SHIP-99999", request);

        assertThat(response).isNotNull();
        assertThat(response.getStatus()).isEqualTo(ShippingStatus.DELIVERED);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(order.getCompletedAt()).isNotNull();
        verify(orderRepository, times(1)).save(order);
    }

    @Test
    void advanceSimulationStep_ShouldAdvanceToArrivedAtLocalHub_WhenDelivering() {
        ShippingOrder shippingOrder = ShippingOrder.builder()
                .id(501L)
                .trackingNumber("ECO-SHIP-55555")
                .shippingType(ShippingType.FORWARD)
                .status(ShippingStatus.DELIVERING)
                .order(order)
                .receiverName("Trần Văn B")
                .logs(new ArrayList<>())
                .build();

        when(shippingOrderRepository.findByTrackingNumber("ECO-SHIP-55555")).thenReturn(Optional.of(shippingOrder));
        when(shippingOrderRepository.save(any(ShippingOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        ShippingOrderResponse response = shippingService.advanceSimulationStep("ECO-SHIP-55555");

        assertThat(response).isNotNull();
        assertThat(response.getStatus()).isEqualTo(ShippingStatus.ARRIVED_AT_LOCAL_HUB);
        assertThat(shippingOrder.getEstimatedDeliveryAt()).isNotNull();
    }

    @Test
    void cancelForwardShipping_ShouldCancelActiveForwardOrders_AndAddLog() {
        ShippingOrder shippingOrder = ShippingOrder.builder()
                .id(601L)
                .trackingNumber("ECO-SHIP-66666")
                .shippingType(ShippingType.FORWARD)
                .status(ShippingStatus.READY_TO_PICK)
                .order(order)
                .logs(new ArrayList<>())
                .build();

        when(shippingOrderRepository.findByOrderId(1L)).thenReturn(List.of(shippingOrder));
        when(shippingOrderRepository.save(any(ShippingOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        shippingService.cancelForwardShipping(1L, "Khách hàng hủy đơn");

        assertThat(shippingOrder.getStatus()).isEqualTo(ShippingStatus.CANCELLED);
        verify(shippingOrderRepository, times(1)).save(shippingOrder);
        verify(shippingLogRepository, times(1)).save(any(ShippingLog.class));
    }

    @Test
    void advanceSimulationStep_ShouldCancelAndStop_WhenOrderIsCancelled() {
        order.setStatus(OrderStatus.CANCELLED);
        ShippingOrder shippingOrder = ShippingOrder.builder()
                .id(701L)
                .trackingNumber("ECO-SHIP-77777")
                .shippingType(ShippingType.FORWARD)
                .status(ShippingStatus.PICKING)
                .order(order)
                .logs(new ArrayList<>())
                .build();

        when(shippingOrderRepository.findByTrackingNumber("ECO-SHIP-77777")).thenReturn(Optional.of(shippingOrder));
        when(shippingOrderRepository.save(any(ShippingOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        ShippingOrderResponse response = shippingService.advanceSimulationStep("ECO-SHIP-77777");

        assertThat(response).isNotNull();
        assertThat(response.getStatus()).isEqualTo(ShippingStatus.CANCELLED);
        verify(shippingLogRepository, times(1)).save(any(ShippingLog.class));
    }

    @Test
    void updateShippingStatus_ShouldNotCompleteOrder_WhenOrderIsCancelled() {
        order.setStatus(OrderStatus.CANCELLED);
        ShippingOrder shippingOrder = ShippingOrder.builder()
                .id(801L)
                .trackingNumber("ECO-SHIP-88888")
                .shippingType(ShippingType.FORWARD)
                .status(ShippingStatus.ARRIVED_AT_LOCAL_HUB)
                .order(order)
                .logs(new ArrayList<>())
                .build();

        when(shippingOrderRepository.findByTrackingNumber("ECO-SHIP-88888")).thenReturn(Optional.of(shippingOrder));
        when(shippingOrderRepository.save(any(ShippingOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateShippingStatusRequest request = UpdateShippingStatusRequest.builder()
                .status(ShippingStatus.DELIVERED)
                .build();

        shippingService.updateShippingStatus("ECO-SHIP-88888", request);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        verify(orderRepository, never()).save(order);
    }

    @Test
    void updateShippingStatus_ShouldCancelOrder_RestoreStock_AndRefund_WhenReturnedToSender() {
        order.setStatus(OrderStatus.CONFIRMED);
        order.setPaymentStatus(PaymentStatus.PAID);
        Product product = Product.builder().id(99L).name("Sản phẩm Eco").build();
        OrderItem item = OrderItem.builder().id(10L).product(product).quantity(2).build();
        order.setItems(List.of(item));

        ShippingOrder shippingOrder = ShippingOrder.builder()
                .id(901L)
                .trackingNumber("ECO-SHIP-99999")
                .shippingType(ShippingType.FORWARD)
                .status(ShippingStatus.DELIVERING)
                .order(order)
                .logs(new ArrayList<>())
                .build();

        when(shippingOrderRepository.findByTrackingNumber("ECO-SHIP-99999")).thenReturn(Optional.of(shippingOrder));
        when(shippingOrderRepository.save(any(ShippingOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateShippingStatusRequest request = UpdateShippingStatusRequest.builder()
                .status(ShippingStatus.RETURNED_TO_SENDER)
                .note("Khách không nhận hàng, hoàn về kho")
                .build();

        shippingService.updateShippingStatus("ECO-SHIP-99999", request);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(order.getCancellationReason()).contains("Khách không nhận hàng, hoàn về kho");
        verify(inventoryRepository, times(1)).incrementStock(99L, 2);
        verify(orderRepository, times(1)).save(order);
    }

    @Test
    void updateShippingStatus_ShouldCancelOrder_AndRestoreStock_WhenDeliveryFailed() {
        order.setStatus(OrderStatus.CONFIRMED);
        order.setPaymentStatus(PaymentStatus.UNPAID);
        Product product = Product.builder().id(105L).name("Nước giặt sinh học").build();
        OrderItem item = OrderItem.builder().id(20L).product(product).quantity(3).build();
        order.setItems(List.of(item));

        ShippingOrder shippingOrder = ShippingOrder.builder()
                .id(902L)
                .trackingNumber("ECO-SHIP-FAILED")
                .shippingType(ShippingType.FORWARD)
                .status(ShippingStatus.DELIVERING)
                .order(order)
                .logs(new ArrayList<>())
                .build();

        when(shippingOrderRepository.findByTrackingNumber("ECO-SHIP-FAILED")).thenReturn(Optional.of(shippingOrder));
        when(shippingOrderRepository.save(any(ShippingOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateShippingStatusRequest request = UpdateShippingStatusRequest.builder()
                .status(ShippingStatus.DELIVERY_FAILED)
                .note("Không liên lạc được khách hàng")
                .build();

        shippingService.updateShippingStatus("ECO-SHIP-FAILED", request);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.getCancellationReason()).contains("Không liên lạc được khách hàng");
        verify(inventoryRepository, times(1)).incrementStock(105L, 3);
        verify(orderRepository, times(1)).save(order);
    }

    @Test
    void advanceSimulationStep_ShouldAdvanceToReturnedToSender_WhenDeliveryFailed() {
        order.setStatus(OrderStatus.CANCELLED);
        ShippingOrder shippingOrder = ShippingOrder.builder()
                .id(903L)
                .trackingNumber("ECO-SHIP-ADV-FAIL")
                .shippingType(ShippingType.FORWARD)
                .status(ShippingStatus.DELIVERY_FAILED)
                .order(order)
                .logs(new ArrayList<>())
                .build();

        when(shippingOrderRepository.findByTrackingNumber("ECO-SHIP-ADV-FAIL")).thenReturn(Optional.of(shippingOrder));
        when(shippingOrderRepository.save(any(ShippingOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        ShippingOrderResponse response = shippingService.advanceSimulationStep("ECO-SHIP-ADV-FAIL");

        assertThat(response.getStatus()).isEqualTo(ShippingStatus.RETURNED_TO_SENDER);
    }
}
