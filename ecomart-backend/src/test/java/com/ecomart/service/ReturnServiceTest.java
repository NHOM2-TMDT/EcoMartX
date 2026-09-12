package com.ecomart.service;

import com.ecomart.dto.request.*;
import com.ecomart.dto.response.ReturnEligibilityResponse;
import com.ecomart.dto.response.ReturnRequestResponse;
import com.ecomart.dto.response.ShippingOrderResponse;
import com.ecomart.entity.*;
import com.ecomart.entity.enums.*;
import com.ecomart.exception.BadRequestException;
import com.ecomart.exception.ConflictException;
import com.ecomart.repository.*;
import com.ecomart.service.impl.ReturnServiceImpl;
import org.junit.jupiter.api.BeforeEach;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReturnServiceTest {

    @Mock
    private ReturnRequestRepository returnRequestRepository;
    @Mock
    private ReturnRequestItemRepository returnRequestItemRepository;
    @Mock
    private ReturnRequestEvidenceRepository returnRequestEvidenceRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private OrderItemRepository orderItemRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private InventoryRepository inventoryRepository;
    @Mock
    private ShippingOrderRepository shippingOrderRepository;
    @Mock
    private PolicyService policyService;
    @Mock
    private ShippingService shippingService;
    @Mock
    private EmailService emailService;

    @InjectMocks
    private ReturnServiceImpl returnService;

    private User user;
    private Order order;
    private Product product;
    private OrderItem orderItem;
    private Policy returnPolicy;
    private Policy warrantyPolicy;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1L).email("customer@ecomart.vn").fullName("Nguyễn Khách Hàng").phoneNumber("0987654321").build();

        product = Product.builder().id(10L).name("Bình Nước Thủy Tinh Eco").build();

        orderItem = OrderItem.builder()
                .id(100L)
                .product(product)
                .productName("Bình Nước Thủy Tinh Eco")
                .quantity(2)
                .unitPrice(BigDecimal.valueOf(120000))
                .lineTotal(BigDecimal.valueOf(240000))
                .returnEligibleUntil(LocalDateTime.now().plusDays(5))
                .warrantyEligibleUntil(LocalDateTime.now().plusDays(100))
                .returnStatus("NONE")
                .build();

        order = Order.builder()
                .id(1000L)
                .orderCode("EM-20260910-TEST")
                .user(user)
                .status(OrderStatus.COMPLETED)
                .completedAt(LocalDateTime.now().minusDays(2))
                .deliveryAddress("Số 1 Phố X, Hà Nội")
                .recipientName("Nguyễn Khách Hàng")
                .recipientPhone("0987654321")
                .paymentMethod(PaymentMethod.COD)
                .paymentStatus(PaymentStatus.PAID)
                .totalAmount(BigDecimal.valueOf(240000))
                .items(new ArrayList<>(List.of(orderItem)))
                .build();

        orderItem.setOrder(order);

        returnPolicy = Policy.builder().id(1L).name("Chính sách đổi trả 7 ngày").policyType(PolicyType.RETURN).durationDays(7).build();
        warrantyPolicy = Policy.builder().id(2L).name("Chính sách bảo hành 6 tháng").policyType(PolicyType.WARRANTY).durationDays(180).build();
    }

    @Test
    void checkReturnEligibility_ShouldReturnEligibleItems_WhenOrderCompletedAndWithinDeadline() {
        when(orderRepository.findById(1000L)).thenReturn(Optional.of(order));
        when(policyService.resolvePolicy(any(), any(), eq(PolicyType.RETURN))).thenReturn(returnPolicy);
        when(policyService.resolvePolicy(any(), any(), eq(PolicyType.WARRANTY))).thenReturn(warrantyPolicy);
        when(returnRequestItemRepository.findByOrderItemId(100L)).thenReturn(List.of());

        ReturnEligibilityResponse response = returnService.checkReturnEligibility(1L, 1000L);

        assertThat(response).isNotNull();
        assertThat(response.isEligibleForAny()).isTrue();
        assertThat(response.getItems()).hasSize(1);
        assertThat(response.getItems().get(0).isReturnEligible()).isTrue();
        assertThat(response.getItems().get(0).getAvailableReturnQuantity()).isEqualTo(2);
    }

    @Test
    void checkReturnEligibility_ShouldReturnNotEligible_WhenOrderNotCompleted() {
        order.setStatus(OrderStatus.CONFIRMED);
        when(orderRepository.findById(1000L)).thenReturn(Optional.of(order));

        ReturnEligibilityResponse response = returnService.checkReturnEligibility(1L, 1000L);

        assertThat(response).isNotNull();
        assertThat(response.isEligibleForAny()).isFalse();
        assertThat(response.getItems()).isEmpty();
    }

    @Test
    void createReturnRequest_ShouldSucceed_WhenValid() {
        CreateReturnRequest request = CreateReturnRequest.builder()
                .orderId(1000L)
                .requestType(ReturnRequestType.RETURN_REFUND)
                .reason("Sản phẩm bị nứt")
                .customerNote("Nứt ở đáy bình")
                .items(List.of(ReturnItemRequest.builder().orderItemId(100L).quantity(1).build()))
                .evidenceUrls(List.of("https://example.com/img1.jpg"))
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(orderRepository.findById(1000L)).thenReturn(Optional.of(order));
        when(orderItemRepository.findById(100L)).thenReturn(Optional.of(orderItem));
        when(returnRequestItemRepository.findByOrderItemId(100L)).thenReturn(List.of());
        when(policyService.resolvePolicy(any(), any(), eq(PolicyType.RETURN))).thenReturn(returnPolicy);

        when(returnRequestRepository.save(any(ReturnRequest.class))).thenAnswer(inv -> {
            ReturnRequest rr = inv.getArgument(0);
            rr.setId(500L);
            rr.setItems(new ArrayList<>());
            rr.setEvidences(new ArrayList<>());
            return rr;
        });

        ReturnRequestResponse response = returnService.createReturnRequest(1L, request);

        assertThat(response).isNotNull();
        assertThat(response.getRequestCode()).startsWith("RET-");
        assertThat(response.getStatus()).isEqualTo(ReturnRequestStatus.PENDING);
        assertThat(response.getRefundAmount()).isEqualByComparingTo(BigDecimal.valueOf(120000));
        verify(emailService, times(1)).sendReturnRequestCreated(any(), any(), any(), any());
    }

    @Test
    void createReturnRequest_ShouldThrowException_WhenQuantityExceeded() {
        CreateReturnRequest request = CreateReturnRequest.builder()
                .orderId(1000L)
                .requestType(ReturnRequestType.RETURN_REFUND)
                .reason("Sản phẩm bị nứt")
                .items(List.of(ReturnItemRequest.builder().orderItemId(100L).quantity(5).build())) // purchased is 2
                .evidenceUrls(List.of("https://example.com/img1.jpg"))
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(orderRepository.findById(1000L)).thenReturn(Optional.of(order));
        when(orderItemRepository.findById(100L)).thenReturn(Optional.of(orderItem));
        when(returnRequestItemRepository.findByOrderItemId(100L)).thenReturn(List.of());

        assertThatThrownBy(() -> returnService.createReturnRequest(1L, request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("vượt quá số lượng còn được đổi trả");
    }

    @Test
    void cancelReturnRequest_ShouldCancelPendingRequest() {
        ReturnRequest returnRequest = ReturnRequest.builder()
                .id(500L)
                .requestCode("RET-12345")
                .user(user)
                .order(order)
                .status(ReturnRequestStatus.PENDING)
                .items(new ArrayList<>())
                .build();

        when(returnRequestRepository.findById(500L)).thenReturn(Optional.of(returnRequest));
        when(returnRequestRepository.save(any(ReturnRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        ReturnRequestResponse response = returnService.cancelReturnRequest(1L, 500L);

        assertThat(response.getStatus()).isEqualTo(ReturnRequestStatus.CANCELLED);
    }

    @Test
    void approveReturnRequest_ShouldApproveAndCreateReverseShipping() {
        ReturnRequest returnRequest = ReturnRequest.builder()
                .id(500L)
                .requestCode("RET-12345")
                .user(user)
                .order(order)
                .status(ReturnRequestStatus.PENDING)
                .items(new ArrayList<>())
                .build();

        when(returnRequestRepository.findById(500L)).thenReturn(Optional.of(returnRequest));
        when(returnRequestRepository.save(any(ReturnRequest.class))).thenAnswer(inv -> inv.getArgument(0));
        when(shippingService.createReverseShipping(any(ReturnRequest.class))).thenReturn(
                ShippingOrderResponse.builder().trackingNumber("ECO-RET-9999").build()
        );

        ReturnRequestResponse response = returnService.approveReturnRequest(500L, AdminApproveReturnRequest.builder().adminNote("Đồng ý").build());

        assertThat(response.getStatus()).isEqualTo(ReturnRequestStatus.APPROVED);
        verify(shippingService, times(1)).createReverseShipping(any());
        verify(emailService, times(1)).sendReturnRequestApproved(any(), any(), any(), eq("ECO-RET-9999"));
    }

    @Test
    void processQCInspection_ShouldSetPartiallyRefunded_WhenPartialItemReturned() {
        ReturnRequestItem rri = ReturnRequestItem.builder()
                .orderItem(orderItem)
                .product(product)
                .quantity(1)
                .unitPrice(BigDecimal.valueOf(120000))
                .build();

        ReturnRequest returnRequest = ReturnRequest.builder()
                .id(500L)
                .requestCode("RET-12345")
                .user(user)
                .order(order)
                .requestType(ReturnRequestType.RETURN_REFUND)
                .status(ReturnRequestStatus.QC_INSPECTING)
                .refundAmount(BigDecimal.valueOf(120000))
                .items(List.of(rri))
                .build();
        rri.setReturnRequest(returnRequest);

        when(returnRequestRepository.findById(500L)).thenReturn(Optional.of(returnRequest));
        when(returnRequestRepository.save(any(ReturnRequest.class))).thenAnswer(inv -> inv.getArgument(0));
        when(returnRequestRepository.findByOrderId(1000L)).thenReturn(List.of(returnRequest));
        when(returnRequestItemRepository.findByOrderItemId(100L)).thenReturn(List.of(rri));

        AdminQCInspectionRequest qcReq = AdminQCInspectionRequest.builder()
                .qcPassed(true)
                .qcNotes("Sản phẩm lỗi 1 chiếc, hoàn tiền một phần")
                .build();

        ReturnRequestResponse response = returnService.processQCInspection(500L, qcReq);

        assertThat(response.getStatus()).isEqualTo(ReturnRequestStatus.COMPLETED);
        assertThat(response.getQcPassed()).isTrue();
        assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.PARTIALLY_REFUNDED);
        assertThat(orderItem.getReturnStatus()).isEqualTo("PARTIALLY_RETURNED");
        verify(inventoryRepository, times(1)).incrementStock(10L, 1);
        verify(orderRepository, times(1)).save(order);
        verify(emailService, times(1)).sendReturnQCResult(any(), any(), any(), eq(true), contains("HOÀN TIỀN"), any());
    }

    @Test
    void processQCInspection_ShouldSetFullyRefunded_WhenAllItemsReturned() {
        ReturnRequestItem rri = ReturnRequestItem.builder()
                .orderItem(orderItem)
                .product(product)
                .quantity(2)
                .unitPrice(BigDecimal.valueOf(120000))
                .build();

        ReturnRequest returnRequest = ReturnRequest.builder()
                .id(501L)
                .requestCode("RET-12346")
                .user(user)
                .order(order)
                .requestType(ReturnRequestType.RETURN_REFUND)
                .status(ReturnRequestStatus.QC_INSPECTING)
                .refundAmount(BigDecimal.valueOf(240000))
                .items(List.of(rri))
                .build();
        rri.setReturnRequest(returnRequest);

        when(returnRequestRepository.findById(501L)).thenReturn(Optional.of(returnRequest));
        when(returnRequestRepository.save(any(ReturnRequest.class))).thenAnswer(inv -> inv.getArgument(0));
        when(returnRequestRepository.findByOrderId(1000L)).thenReturn(List.of(returnRequest));
        when(returnRequestItemRepository.findByOrderItemId(100L)).thenReturn(List.of(rri));

        AdminQCInspectionRequest qcReq = AdminQCInspectionRequest.builder()
                .qcPassed(true)
                .qcNotes("Trả toàn bộ 2 sản phẩm")
                .build();

        ReturnRequestResponse response = returnService.processQCInspection(501L, qcReq);

        assertThat(response.getStatus()).isEqualTo(ReturnRequestStatus.COMPLETED);
        assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(orderItem.getReturnStatus()).isEqualTo("RETURNED");
        verify(inventoryRepository, times(1)).incrementStock(10L, 2);
        verify(orderRepository, times(1)).save(order);
    }

    @Test
    void processQCInspection_ShouldKeepPaid_WhenExchange() {
        ReturnRequestItem rri = ReturnRequestItem.builder()
                .orderItem(orderItem)
                .product(product)
                .quantity(1)
                .unitPrice(BigDecimal.valueOf(120000))
                .build();

        ReturnRequest returnRequest = ReturnRequest.builder()
                .id(502L)
                .requestCode("RET-12347")
                .user(user)
                .order(order)
                .requestType(ReturnRequestType.RETURN_EXCHANGE)
                .status(ReturnRequestStatus.QC_INSPECTING)
                .items(List.of(rri))
                .build();
        rri.setReturnRequest(returnRequest);

        when(returnRequestRepository.findById(502L)).thenReturn(Optional.of(returnRequest));
        when(returnRequestRepository.save(any(ReturnRequest.class))).thenAnswer(inv -> inv.getArgument(0));
        when(returnRequestItemRepository.findByOrderItemId(100L)).thenReturn(List.of(rri));

        AdminQCInspectionRequest qcReq = AdminQCInspectionRequest.builder()
                .qcPassed(true)
                .qcNotes("Đổi sản phẩm mới cho khách")
                .build();

        ReturnRequestResponse response = returnService.processQCInspection(502L, qcReq);

        assertThat(response.getStatus()).isEqualTo(ReturnRequestStatus.COMPLETED);
        assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(orderItem.getReturnStatus()).isEqualTo("PARTIALLY_EXCHANGED");
        verify(emailService, times(1)).sendReturnQCResult(any(), any(), any(), eq(true), eq("ĐỔI SẢN PHẨM MỚI"), any());
    }
}
