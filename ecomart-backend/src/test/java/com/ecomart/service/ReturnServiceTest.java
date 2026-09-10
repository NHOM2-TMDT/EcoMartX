package com.ecomart.service;

import com.ecomart.dto.request.CreateReturnRequest;
import com.ecomart.dto.request.MarkReturningRequest;
import com.ecomart.dto.request.RefundRequest;
import com.ecomart.dto.response.ReturnResponse;
import com.ecomart.entity.*;
import com.ecomart.entity.enums.*;
import com.ecomart.exception.*;
import com.ecomart.repository.*;
import com.ecomart.service.impl.ReturnServiceImpl;
import com.ecomart.service.media.MediaStorageService;
import com.ecomart.service.media.StoredEvidence;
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
import org.springframework.data.domain.PageImpl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReturnServiceTest {

    @Mock
    private OrderItemRepository orderItemRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ReturnRequestRepository returnRequestRepository;
    @Mock
    private RefundRepository refundRepository;
    @Mock
    private EvidenceImageRepository evidenceImageRepository;
    @Mock
    private InventoryRepository inventoryRepository;
    @Mock
    private ShipmentRepository shipmentRepository;
    @Mock
    private MediaStorageService mediaStorageService;
    @Mock
    private ShippingProviderAdapter shippingProviderAdapter;

    @InjectMocks
    private ReturnServiceImpl returnService;

    private User user;
    private User otherUser;
    private Product product;
    private Order order;
    private OrderItem orderItem;
    private ReturnRequest returnRequest;
    private Inventory inventory;

    private static final String EVIDENCE_KEY = "11111111-1111-1111-1111-111111111111";

    @BeforeEach
    void setUp() {
        user = User.builder().id(1L).email("customer@ecomart.com").fullName("Nguyen Van A").build();
        otherUser = User.builder().id(2L).email("other@ecomart.com").fullName("Other User").build();

        product = Product.builder()
                .id(100L)
                .name("Bình giữ nhiệt Eco")
                .sellingPrice(BigDecimal.valueOf(200000))
                .isVisible(true)
                .build();

        order = Order.builder()
                .id(1000L)
                .user(user)
                .orderCode("EM-20260901-0001")
                .status(OrderStatus.COMPLETED)
                .paymentMethod(PaymentMethod.COD)
                .paymentStatus(PaymentStatus.PAID)
                .totalAmount(BigDecimal.valueOf(400000))
                .subtotalAmount(BigDecimal.valueOf(400000))
                .shippingFee(BigDecimal.ZERO)
                .deliveryAddress("123 Street, HCM")
                .completedAt(LocalDateTime.now().minusDays(1))
                .build();

        orderItem = OrderItem.builder()
                .id(200L)
                .order(order)
                .product(product)
                .productName(product.getName())
                .unitPrice(BigDecimal.valueOf(200000))
                .quantity(2)
                .lineTotal(BigDecimal.valueOf(400000))
                .build();

        returnRequest = ReturnRequest.builder()
                .id(300L)
                .orderItem(orderItem)
                .user(user)
                .requestedQuantity(1)
                .reason(ReturnReason.DAMAGED)
                .status(ReturnRequestStatus.RECEIVED)
                .requestedAt(LocalDateTime.now().minusDays(1))
                .build();

        inventory = Inventory.builder()
                .id(1L)
                .product(product)
                .quantity(10)
                .build();
    }

    private void stubOrderLookup() {
        when(orderRepository.findById(1000L)).thenReturn(Optional.of(order));
    }

    private void stubReturnLookup() {
        when(returnRequestRepository.findById(300L)).thenReturn(Optional.of(returnRequest));
    }

    private CreateReturnRequest validCreateRequest() {
        return new CreateReturnRequest(200L, 1, ReturnReason.DAMAGED, "Hàng bị móp", List.of(EVIDENCE_KEY));
    }

    private void stubCreateReturnPrereqs(int activeQuantity) {
        stubOrderLookup();
        when(orderItemRepository.findByIdWithLock(200L)).thenReturn(Optional.of(orderItem));
        when(returnRequestRepository.sumActiveRequestedQuantity(200L)).thenReturn(activeQuantity);
        when(mediaStorageService.isOwnedBy(1L, EVIDENCE_KEY)).thenReturn(true);
        when(evidenceImageRepository.existsByStorageKey(EVIDENCE_KEY)).thenReturn(false);
        when(returnRequestRepository.save(any(ReturnRequest.class))).thenAnswer(inv -> inv.getArgument(0));
        when(mediaStorageService.getOwnedEvidence(1L, EVIDENCE_KEY))
                .thenReturn(Optional.of(new StoredEvidence(EVIDENCE_KEY, "/uploads/evidence/e.jpg",
                        "e.jpg", "image/jpeg", 1024L)));
        when(evidenceImageRepository.findByReturnRequestId(any())).thenReturn(List.of());
        when(refundRepository.findByReturnRequestId(any())).thenReturn(Optional.empty());
    }

    // ==========================================
    // CREATE RETURN (RET-01..07)
    // ==========================================

    @Test
    @DisplayName("Tạo return thành công cho đơn COMPLETED trong 7 ngày")
    void createReturn_Success() {
        stubCreateReturnPrereqs(0);

        ReturnResponse response = returnService.createReturn(1L, 1000L, validCreateRequest());

        assertThat(response).isNotNull();
        assertThat(response.getStatus()).isEqualTo(ReturnRequestStatus.REQUESTED);
        assertThat(response.getRequestedQuantity()).isEqualTo(1);
        assertThat(response.getOrderCode()).isEqualTo("EM-20260901-0001");
        verify(mediaStorageService, times(1)).markAttached(EVIDENCE_KEY);
        verify(evidenceImageRepository, times(1)).save(any(EvidenceImage.class));
    }

    @Test
    @DisplayName("RET-01: ném 403 khi đơn không thuộc user")
    void createReturn_Throws403_WhenOrderNotOwned() {
        stubOrderLookup();
        order.setUser(otherUser);

        assertThatThrownBy(() -> returnService.createReturn(1L, 1000L, validCreateRequest()))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("không có quyền");
    }

    @Test
    @DisplayName("RET-02: ném 409 khi đơn chưa COMPLETED")
    void createReturn_Throws409_WhenOrderNotCompleted() {
        stubOrderLookup();
        order.setStatus(OrderStatus.DELIVERED);

        assertThatThrownBy(() -> returnService.createReturn(1L, 1000L, validCreateRequest()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("hoàn thành (COMPLETED)");
    }

    @Test
    @DisplayName("RET-03: ném 422 khi quá 7 ngày kể từ completedAt")
    void createReturn_Throws422_WhenPastDeadline() {
        stubOrderLookup();
        order.setCompletedAt(LocalDateTime.now().minusDays(8));

        assertThatThrownBy(() -> returnService.createReturn(1L, 1000L, validCreateRequest()))
                .isInstanceOf(UnprocessableEntityException.class)
                .hasMessageContaining("quá 7 ngày");
    }

    @Test
    @DisplayName("RET-05: ném 422 khi tổng quantity trả vượt số lượng đã mua")
    void createReturn_Throws422_WhenQuantityExceedsAvailable() {
        stubOrderLookup();
        when(orderItemRepository.findByIdWithLock(200L)).thenReturn(Optional.of(orderItem));
        // đã có 1 active return (sumActiveRequestedQuantity = 1), item.quantity = 2
        when(returnRequestRepository.sumActiveRequestedQuantity(200L)).thenReturn(1);

        CreateReturnRequest request = new CreateReturnRequest(200L, 2, ReturnReason.DAMAGED,
                "Hàng bị móp", List.of(EVIDENCE_KEY));

        assertThatThrownBy(() -> returnService.createReturn(1L, 1000L, request))
                .isInstanceOf(UnprocessableEntityException.class)
                .hasMessageContaining("còn có thể trả");
    }

    @Test
    @DisplayName("RET-06: ném 400 khi reason OTHER không có description")
    void createReturn_Throws400_WhenOtherReasonWithoutDescription() {
        stubOrderLookup();
        CreateReturnRequest request = new CreateReturnRequest(200L, 1, ReturnReason.OTHER, null,
                List.of(EVIDENCE_KEY));

        assertThatThrownBy(() -> returnService.createReturn(1L, 1000L, request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("mô tả chi tiết");
    }

    @Test
    @DisplayName("RET-07: ném 403 khi evidence không thuộc quyền sở hữu user")
    void createReturn_Throws403_WhenEvidenceNotOwned() {
        stubOrderLookup();
        when(orderItemRepository.findByIdWithLock(200L)).thenReturn(Optional.of(orderItem));
        when(returnRequestRepository.sumActiveRequestedQuantity(200L)).thenReturn(0);
        when(mediaStorageService.isOwnedBy(1L, EVIDENCE_KEY)).thenReturn(false);

        assertThatThrownBy(() -> returnService.createReturn(1L, 1000L, validCreateRequest()))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("không thuộc quyền sở hữu");
    }

    @Test
    @DisplayName("RET-07: ném 409 khi evidence đã attach vào request khác")
    void createReturn_Throws409_WhenEvidenceAlreadyAttached() {
        stubOrderLookup();
        when(orderItemRepository.findByIdWithLock(200L)).thenReturn(Optional.of(orderItem));
        when(returnRequestRepository.sumActiveRequestedQuantity(200L)).thenReturn(0);
        when(mediaStorageService.isOwnedBy(1L, EVIDENCE_KEY)).thenReturn(true);
        when(evidenceImageRepository.existsByStorageKey(EVIDENCE_KEY)).thenReturn(true);

        assertThatThrownBy(() -> returnService.createReturn(1L, 1000L, validCreateRequest()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("đã được sử dụng");
    }

    // ==========================================
    // MARK RETURNING
    // ==========================================

    @Test
    @DisplayName("Customer xác nhận gửi hàng trả: APPROVED → RETURNING")
    void markReturning_Success() {
        returnRequest.setStatus(ReturnRequestStatus.APPROVED);
        stubReturnLookup();
        when(returnRequestRepository.save(any(ReturnRequest.class))).thenAnswer(inv -> inv.getArgument(0));
        when(evidenceImageRepository.findByReturnRequestId(any())).thenReturn(List.of());
        when(refundRepository.findByReturnRequestId(any())).thenReturn(Optional.empty());

        ReturnResponse response = returnService.markReturning(1L, 300L,
                new MarkReturningRequest("EM-RETURN-001"));

        assertThat(response.getStatus()).isEqualTo(ReturnRequestStatus.RETURNING);
        assertThat(response.getReturnTrackingCode()).isEqualTo("EM-RETURN-001");
    }

    @Test
    @DisplayName("Ném 409 khi mark-returning ở trạng thái khác APPROVED")
    void markReturning_Throws409_WhenNotApproved() {
        stubReturnLookup();

        assertThatThrownBy(() -> returnService.markReturning(1L, 300L, new MarkReturningRequest()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("APPROVED");
    }

    @Test
    @DisplayName("Ném 403 khi user không sở hữu request")
    void markReturning_Throws403_WhenNotOwner() {
        returnRequest.setStatus(ReturnRequestStatus.APPROVED);
        returnRequest.setUser(otherUser);
        stubReturnLookup();

        assertThatThrownBy(() -> returnService.markReturning(1L, 300L, new MarkReturningRequest()))
                .isInstanceOf(ForbiddenException.class);
    }

    // ==========================================
    // ADMIN: APPROVE / REJECT
    // ==========================================

    @Test
    @DisplayName("Approve: REQUESTED → APPROVED kèm decisionNote")
    void approve_Success() {
        returnRequest.setStatus(ReturnRequestStatus.REQUESTED);
        stubReturnLookup();
        when(returnRequestRepository.save(any(ReturnRequest.class))).thenAnswer(inv -> inv.getArgument(0));
        when(evidenceImageRepository.findByReturnRequestId(any())).thenReturn(List.of());
        when(refundRepository.findByReturnRequestId(any())).thenReturn(Optional.empty());

        ReturnResponse response = returnService.approve(300L, "Đồng ý trả hàng");

        assertThat(response.getStatus()).isEqualTo(ReturnRequestStatus.APPROVED);
        assertThat(response.getApprovedAt()).isNotNull();
        assertThat(response.getDecisionNote()).isEqualTo("Đồng ý trả hàng");
    }

    @Test
    @DisplayName("Ném 409 khi approve request không ở REQUESTED")
    void approve_Throws409_WhenNotRequested() {
        stubReturnLookup();

        assertThatThrownBy(() -> returnService.approve(300L, null))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("REQUESTED");
    }

    @Test
    @DisplayName("Reject: REQUESTED → REJECTED, bắt buộc decisionNote")
    void reject_Success() {
        returnRequest.setStatus(ReturnRequestStatus.REQUESTED);
        stubReturnLookup();
        when(returnRequestRepository.save(any(ReturnRequest.class))).thenAnswer(inv -> inv.getArgument(0));
        when(evidenceImageRepository.findByReturnRequestId(any())).thenReturn(List.of());
        when(refundRepository.findByReturnRequestId(any())).thenReturn(Optional.empty());

        ReturnResponse response = returnService.reject(300L, "Hàng không đủ điều kiện");

        assertThat(response.getStatus()).isEqualTo(ReturnRequestStatus.REJECTED);
        assertThat(response.getResolvedAt()).isNotNull();
    }

    @Test
    @DisplayName("Ném 400 khi reject không có decisionNote")
    void reject_Throws400_WhenNoDecisionNote() {
        returnRequest.setStatus(ReturnRequestStatus.REQUESTED);
        stubReturnLookup();

        assertThatThrownBy(() -> returnService.reject(300L, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("lý do từ chối");
    }

    // ==========================================
    // ADMIN: RECEIVE (RET-09)
    // ==========================================

    @Test
    @DisplayName("Receive: RETURNING → RECEIVED, cộng tồn kho một lần")
    void receive_Success() {
        returnRequest.setStatus(ReturnRequestStatus.RETURNING);
        stubReturnLookup();
        when(inventoryRepository.findByProductIdWithLock(100L)).thenReturn(Optional.of(inventory));
        when(returnRequestRepository.save(any(ReturnRequest.class))).thenAnswer(inv -> inv.getArgument(0));
        when(evidenceImageRepository.findByReturnRequestId(any())).thenReturn(List.of());
        when(refundRepository.findByReturnRequestId(any())).thenReturn(Optional.empty());

        ReturnResponse response = returnService.receive(300L);

        assertThat(response.getStatus()).isEqualTo(ReturnRequestStatus.RECEIVED);
        assertThat(response.getStockRestoredAt()).isNotNull();
        assertThat(inventory.getQuantity()).isEqualTo(11); // 10 + 1
    }

    @Test
    @DisplayName("Receive hai lần bị chặn: không cộng tồn kho lần hai")
    void receive_Throws409_WhenStockAlreadyRestored() {
        returnRequest.setStatus(ReturnRequestStatus.RETURNING);
        returnRequest.setStockRestoredAt(LocalDateTime.now());
        stubReturnLookup();

        assertThatThrownBy(() -> returnService.receive(300L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("đã được cộng");
        verify(inventoryRepository, never()).findByProductIdWithLock(anyLong());
    }

    @Test
    @DisplayName("Ném 409 khi receive request chưa RETURNING")
    void receive_Throws409_WhenNotReturning() {
        stubReturnLookup();

        assertThatThrownBy(() -> returnService.receive(300L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("RETURNING");
    }

    // ==========================================
    // ADMIN: REFUND (RET-10, RET-11, ceiling)
    // ==========================================

    @Test
    @DisplayName("Tạo refund PENDING với amount trong hạn mức")
    void refund_CreatePending_Success() {
        stubReturnLookup();
        when(returnRequestRepository.save(any(ReturnRequest.class))).thenAnswer(inv -> inv.getArgument(0));
        java.util.concurrent.atomic.AtomicReference<Refund> savedRefund = new java.util.concurrent.atomic.AtomicReference<>();
        when(refundRepository.save(any(Refund.class))).thenAnswer(inv -> {
            savedRefund.set(inv.getArgument(0));
            return inv.getArgument(0);
        });
        when(evidenceImageRepository.findByReturnRequestId(anyLong())).thenReturn(List.of());
        // Lần gọi đầu (kiểm tra refund cũ) trả empty; lần sau (map response) trả refund vừa lưu
        when(refundRepository.findByReturnRequestId(300L))
                .thenAnswer(inv -> Optional.ofNullable(savedRefund.get()));

        ReturnResponse response = returnService.createOrCompleteRefund(300L,
                new RefundRequest(BigDecimal.valueOf(200000), RefundMethod.BANK_TRANSFER,
                        "REF-001", null, false), 99L);

        assertThat(response.getStatus()).isEqualTo(ReturnRequestStatus.RECEIVED);
        assertThat(response.getRefund()).isNotNull();
        assertThat(response.getRefund().getStatus()).isEqualTo(RefundStatus.PENDING);
        assertThat(response.getRefund().getExternalReference()).isEqualTo("REF-001");
    }

    @Test
    @DisplayName("Refund COMPLETED một lần: ReturnRequest → REFUNDED")
    void refund_Complete_Success() {
        stubReturnLookup();
        when(returnRequestRepository.save(any(ReturnRequest.class))).thenAnswer(inv -> inv.getArgument(0));
        java.util.concurrent.atomic.AtomicReference<Refund> savedRefund = new java.util.concurrent.atomic.AtomicReference<>();
        when(refundRepository.save(any(Refund.class))).thenAnswer(inv -> {
            savedRefund.set(inv.getArgument(0));
            return inv.getArgument(0);
        });
        when(evidenceImageRepository.findByReturnRequestId(anyLong())).thenReturn(List.of());
        when(refundRepository.findByReturnRequestId(300L))
                .thenAnswer(inv -> Optional.ofNullable(savedRefund.get()));

        ReturnResponse response = returnService.createOrCompleteRefund(300L,
                new RefundRequest(BigDecimal.valueOf(200000), RefundMethod.CASH,
                        null, "Đã chuyển tiền mặt", true), 99L);

        assertThat(response.getStatus()).isEqualTo(ReturnRequestStatus.REFUNDED);
        assertThat(response.getResolvedAt()).isNotNull();
        assertThat(response.getRefund().getStatus()).isEqualTo(RefundStatus.COMPLETED);
        assertThat(response.getRefund().getProcessedByUserName()).isNull(); // user proxy không nạp fullName
    }

    @Test
    @DisplayName("Ném 422 khi amount vượt hạn mức pro-rata")
    void refund_Throws422_WhenAmountExceedsCeiling() {
        stubReturnLookup();

        assertThatThrownBy(() -> returnService.createOrCompleteRefund(300L,
                new RefundRequest(BigDecimal.valueOf(250000), RefundMethod.BANK_TRANSFER,
                        null, null, false), 99L))
                .isInstanceOf(UnprocessableEntityException.class)
                .hasMessageContaining("hạn mức");
    }

    @Test
    @DisplayName("Ném 409 khi refund đã COMPLETED (chỉ một lần)")
    void refund_Throws409_WhenAlreadyCompleted() {
        stubReturnLookup();
        Refund completedRefund = Refund.builder()
                .id(1L)
                .returnRequest(returnRequest)
                .amount(BigDecimal.valueOf(200000))
                .status(RefundStatus.COMPLETED)
                .method(RefundMethod.CASH)
                .build();
        when(refundRepository.findByReturnRequestId(300L)).thenReturn(Optional.of(completedRefund));

        assertThatThrownBy(() -> returnService.createOrCompleteRefund(300L,
                new RefundRequest(BigDecimal.valueOf(200000), RefundMethod.CASH,
                        null, null, false), 99L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("một lần");
    }

    @Test
    @DisplayName("Ném 409 khi refund cho request chưa RECEIVED")
    void refund_Throws409_WhenReturnNotReceived() {
        returnRequest.setStatus(ReturnRequestStatus.APPROVED);
        stubReturnLookup();

        assertThatThrownBy(() -> returnService.createOrCompleteRefund(300L,
                new RefundRequest(BigDecimal.valueOf(200000), RefundMethod.CASH,
                        null, null, false), 99L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("RECEIVED");
    }

    // ==========================================
    // ADMIN: REPLACE (RET-10, RET-12)
    // ==========================================

    @Test
    @DisplayName("Replace: trừ tồn kho, tạo replacement shipment, → REPLACED")
    void replace_Success() {
        stubReturnLookup();
        when(inventoryRepository.findByProductIdWithLock(100L)).thenReturn(Optional.of(inventory));
        when(shipmentRepository.save(any(Shipment.class))).thenAnswer(inv -> {
            Shipment saved = inv.getArgument(0);
            saved.setId(900L);
            return saved;
        });
        when(shippingProviderAdapter.quote(any(ShippingQuoteRequest.class)))
                .thenReturn(new ShippingQuote(ShippingProvider.MOCK, BigDecimal.ZERO,
                        LocalDateTime.now().plusDays(3)));
        when(returnRequestRepository.save(any(ReturnRequest.class))).thenAnswer(inv -> inv.getArgument(0));
        when(evidenceImageRepository.findByReturnRequestId(any())).thenReturn(List.of());
        when(refundRepository.findByReturnRequestId(any())).thenReturn(Optional.empty());

        ReturnResponse response = returnService.replace(300L);

        assertThat(response.getStatus()).isEqualTo(ReturnRequestStatus.REPLACED);
        assertThat(response.getReplacementShipmentId()).isNotNull();
        assertThat(response.getReplacementShipment()).isNotNull();
        assertThat(response.getReplacementShipment().getShipmentType()).isEqualTo(ShipmentType.REPLACEMENT);
        assertThat(inventory.getQuantity()).isEqualTo(9); // 10 - 1
    }

    @Test
    @DisplayName("Ném 422 khi không đủ tồn kho để thay thế")
    void replace_Throws422_WhenInsufficientStock() {
        stubReturnLookup();
        inventory.setQuantity(0);
        when(inventoryRepository.findByProductIdWithLock(100L)).thenReturn(Optional.of(inventory));

        assertThatThrownBy(() -> returnService.replace(300L))
                .isInstanceOf(UnprocessableEntityException.class)
                .hasMessageContaining("Không đủ tồn kho");
        verify(shipmentRepository, never()).save(any(Shipment.class));
    }

    @Test
    @DisplayName("Ném 409 khi replace mà đã tạo refund (RET-10)")
    void replace_Throws409_WhenRefundExists() {
        stubReturnLookup();
        when(refundRepository.findByReturnRequestId(300L)).thenReturn(Optional.of(
                Refund.builder().id(1L).returnRequest(returnRequest)
                        .amount(BigDecimal.ONE).status(RefundStatus.PENDING)
                        .method(RefundMethod.CASH).build()));

        assertThatThrownBy(() -> returnService.replace(300L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("tạo hoàn tiền");
        verify(inventoryRepository, never()).findByProductIdWithLock(anyLong());
    }

    // ==========================================
    // ADMIN: QUEUE & DETAIL
    // ==========================================

    @Test
    @DisplayName("Queue admin trả về PageResponse phân trang")
    void getAdminReturns_ReturnsPage() {
        when(returnRequestRepository.findAll(any(org.springframework.data.jpa.domain.Specification.class),
                any(org.springframework.data.domain.Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(returnRequest)));
        when(evidenceImageRepository.findByReturnRequestId(any())).thenReturn(List.of());
        when(refundRepository.findByReturnRequestId(any())).thenReturn(Optional.empty());

        var response = returnService.getAdminReturns(1, 10, null, null);

        assertThat(response.getItems()).hasSize(1);
        assertThat(response.getPagination().getTotalItems()).isEqualTo(1);
    }

    @Test
    @DisplayName("Customer xem chi tiết request của mình")
    void getReturnDetail_Success() {
        stubReturnLookup();
        when(evidenceImageRepository.findByReturnRequestId(any())).thenReturn(List.of());
        when(refundRepository.findByReturnRequestId(any())).thenReturn(Optional.empty());

        ReturnResponse response = returnService.getReturnDetail(1L, 300L);

        assertThat(response.getId()).isEqualTo(300L);
        assertThat(response.getProductName()).isEqualTo("Bình giữ nhiệt Eco");
    }

    @Test
    @DisplayName("Ném 403 khi customer xem request của người khác")
    void getReturnDetail_Throws403_WhenNotOwner() {
        returnRequest.setUser(otherUser);
        stubReturnLookup();

        assertThatThrownBy(() -> returnService.getReturnDetail(1L, 300L))
                .isInstanceOf(ForbiddenException.class);
    }
}