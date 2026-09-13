package com.ecomart.config.seed;

import com.ecomart.entity.Order;
import com.ecomart.entity.OrderItem;
import com.ecomart.entity.ReturnRequest;
import com.ecomart.entity.ReturnRequestEvidence;
import com.ecomart.entity.ReturnRequestItem;
import com.ecomart.entity.enums.PaymentStatus;
import com.ecomart.entity.enums.ReturnRequestStatus;
import com.ecomart.entity.enums.ReturnRequestType;
import com.ecomart.entity.enums.ShippingStatus;
import com.ecomart.repository.OrderItemRepository;
import com.ecomart.repository.OrderRepository;
import com.ecomart.repository.ReturnRequestEvidenceRepository;
import com.ecomart.repository.ReturnRequestItemRepository;
import com.ecomart.repository.ReturnRequestRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Seeder domain ĐỔI TRẢ / BẢO HÀNH: 7 yêu cầu trải đủ trạng thái từ PENDING → COMPLETED/REJECTED/QC_FAILED,
 * kèm mặt hàng, ảnh minh chứng, vận đơn thu hồi và cập nhật trạng thái đổi trả của dòng hàng.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DemoReturnSeeder {

    private final ReturnRequestRepository returnRequestRepository;
    private final ReturnRequestItemRepository returnRequestItemRepository;
    private final ReturnRequestEvidenceRepository returnRequestEvidenceRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderRepository orderRepository;
    private final DemoShippingSeeder shippingSeeder;
    private final DemoSeedSupport support;
    private final DemoSeedContext context;

    public void seed() {
        if (context.isSkipped() || context.getScenarioOrders() == null) {
            return;
        }

        DemoScenarioOrders scenarios = context.getScenarioOrders();
        List<String> reasons = support.returnReasons();
        List<String> evidence = support.evidenceUrls();
        LocalDateTime now = LocalDateTime.now();

        // 1. PENDING — khách vừa gửi yêu cầu đổi trả, chờ Manager duyệt.
        ReturnRequest pending = createReturn(scenarios.returnPendingRefund(),
                ReturnRequestType.RETURN_REFUND, ReturnRequestStatus.PENDING, now.minusHours(20), reasons.get(0),
                "Sản phẩm bị hở ren ở phần nắp, mình đã chụp ảnh khi vừa mở hộp.",
                List.of(0), evidence, 1,
                new ReturnExtras(null, null, null, null, null, null));
        updateItemReturnStatus(pending, "REQUESTED");

        // 2. APPROVED — đã duyệt và đang chờ thu hồi.
        ReturnRequest approved = createReturn(scenarios.returnApprovedExchange(),
                ReturnRequestType.RETURN_EXCHANGE, ReturnRequestStatus.APPROVED, now.minusDays(7), reasons.get(5),
                "Mình muốn đổi sang size lớn hơn, sản phẩm còn nguyên tem.",
                List.of(0), List.of(), 0,
                new ReturnExtras("Đã xác minh với khách qua hotline, đồng ý đổi size.", null, null, null,
                        now.minusDays(5), null));
        updateItemReturnStatus(approved, "RETURNING");

        // 3. REJECTED — bảo hành quá hạn nên bị từ chối.
        ReturnRequest rejected = createReturn(scenarios.returnRejectedWarranty(),
                ReturnRequestType.WARRANTY, ReturnRequestStatus.REJECTED, now.minusDays(40), reasons.get(3),
                "Đèn không sạc được nữa sau khi dùng gần 3 tháng.",
                List.of(0), evidence, 1,
                new ReturnExtras("Sản phẩm đã quá thời hạn bảo hành.",
                        "Thời hạn bảo hành 12 tháng chỉ áp dụng cho đèn bàn tre, sản phẩm này thuộc nhóm gia dụng tiêu chuẩn 180 ngày.",
                        null, null, null, null));
        updateItemReturnStatus(rejected, "NONE");

        // 4. RETURNING — hàng đang trên đường hoàn về kho, có vận đơn ngược.
        ReturnRequest returning = createReturn(scenarios.returnReturningRefund(),
                ReturnRequestType.RETURN_REFUND, ReturnRequestStatus.RETURNING, now.minusDays(9), reasons.get(1),
                "Shop giao cho mình sai dung tích so với đơn đặt hàng.",
                List.of(0, 1), evidence, 2,
                new ReturnExtras("Đã duyệt, bưu tá sẽ tới lấy hàng trong 24h.", null, null, null,
                        now.minusDays(7), null));
        shippingSeeder.createReverseShipping(returning, returning.getOrder(), ShippingStatus.DELIVERING);
        updateItemReturnStatus(returning, "RETURNING");

        // 5. QC_PASSED — QC đạt, đang chờ đóng hàng bảo hành cho khách.
        ReturnRequest qcPassed = createReturn(scenarios.returnQcPassedWarranty(),
                ReturnRequestType.WARRANTY, ReturnRequestStatus.QC_PASSED, now.minusDays(16), reasons.get(0),
                "Bo mạch sạc của đèn bị lỗi, mình gửi kèm video mô tả lỗi.",
                List.of(0), evidence, 1,
                new ReturnExtras("Đã nhận hàng hoàn, chuyển bộ phận kỹ thuật kiểm tra.", null,
                        "Đã kiểm tra: bo mạch sạc lỗi do nhà sản xuất, đủ điều kiện bảo hành.", true,
                        now.minusDays(12), null));
        updateItemReturnStatus(qcPassed, "RETURNING");

        // 6. COMPLETED — hoàn tiền một phần (chỉ 1 trong 2 món của đơn).
        ReturnRequest completed = createReturn(scenarios.returnCompletedRefund(),
                ReturnRequestType.RETURN_REFUND, ReturnRequestStatus.COMPLETED, now.minusDays(24), reasons.get(2),
                "Túi bị rách đường may ở quai khi mình vừa đeo lên.",
                List.of(0), evidence, 2,
                new ReturnExtras("Đã duyệt và nhận hàng hoàn.", null,
                        "QC đạt, hàng còn nguyên tem mác. Đã hoàn tiền một phần cho khách.", true,
                        now.minusDays(20), now.minusDays(18)));
        updateItemReturnStatus(completed, "PARTIALLY_RETURNED");

        BigDecimal refund = completed.getRefundAmount() != null ? completed.getRefundAmount() : BigDecimal.ZERO;
        Order refundedOrder = completed.getOrder();
        refundedOrder.setPaymentStatus(refund.compareTo(refundedOrder.getTotalAmount()) >= 0
                ? PaymentStatus.REFUNDED
                : PaymentStatus.PARTIALLY_REFUNDED);
        orderRepository.save(refundedOrder);

        // 7. QC_FAILED — hàng không đủ điều kiện, sẽ gửi trả lại khách.
        ReturnRequest qcFailed = createReturn(scenarios.returnQcFailedRefund(),
                ReturnRequestType.RETURN_REFUND, ReturnRequestStatus.QC_FAILED, now.minusDays(28), reasons.get(3),
                "Mình thấy sản phẩm không đúng như mô tả trên website.",
                List.of(0), evidence, 1,
                new ReturnExtras("Đã nhận hàng hoàn và chuyển QC.", null,
                        "QC không đạt: sản phẩm đã qua sử dụng, không còn đủ điều kiện đổi trả.", false,
                        now.minusDays(24), null));
        updateItemReturnStatus(qcFailed, "NONE");

        log.info("[Demo Seed][Return] {} yêu cầu đổi trả/bảo hành, {} mặt hàng, {} ảnh minh chứng.",
                returnRequestRepository.count(), returnRequestItemRepository.count(),
                returnRequestEvidenceRepository.count());
    }

    /** Các trường tuỳ kịch bản cho yêu cầu đổi trả, gom lại để danh sách tham số không quá dài. */
    private record ReturnExtras(String adminNote, String rejectionReason, String qcNotes,
                                Boolean qcPassed, LocalDateTime approvedAt, LocalDateTime completedAt) {
    }

    private ReturnRequest createReturn(Order order,
                                       ReturnRequestType type,
                                       ReturnRequestStatus status,
                                       LocalDateTime createdAt,
                                       String reason,
                                       String customerNote,
                                       List<Integer> itemIndexes,
                                       List<String> evidenceUrls,
                                       int evidenceCount,
                                       ReturnExtras extras) {
        ReturnRequest returnRequest = ReturnRequest.builder()
                .requestCode(support.nextReturnCode(createdAt.toLocalDate()))
                .user(order.getUser())
                .order(order)
                .requestType(type)
                .status(status)
                .reason(reason)
                .customerNote(customerNote)
                .refundAmount(BigDecimal.ZERO)
                .pickupAddress(order.getDeliveryAddress())
                .pickupContactName(order.getRecipientName())
                .pickupContactPhone(order.getRecipientPhone())
                .adminNote(extras.adminNote())
                .rejectionReason(extras.rejectionReason())
                .qcNotes(extras.qcNotes())
                .qcPassed(extras.qcPassed())
                .approvedAt(extras.approvedAt())
                .completedAt(extras.completedAt())
                .build();

        BigDecimal refundAmount = BigDecimal.ZERO;
        List<ReturnRequestItem> items = new ArrayList<>();
        for (Integer index : itemIndexes) {
            if (order.getItems() == null || index >= order.getItems().size()) {
                continue;
            }
            OrderItem orderItem = order.getItems().get(index);
            items.add(ReturnRequestItem.builder()
                    .returnRequest(returnRequest)
                    .orderItem(orderItem)
                    .product(orderItem.getProduct())
                    .productName(orderItem.getProductName())
                    .quantity(orderItem.getQuantity())
                    .unitPrice(orderItem.getUnitPrice())
                    .build());

            if (type == ReturnRequestType.RETURN_REFUND) {
                refundAmount = refundAmount.add(
                        orderItem.getUnitPrice().multiply(BigDecimal.valueOf(orderItem.getQuantity())));
            }
        }
        returnRequest.setRefundAmount(refundAmount);
        returnRequest.setItems(items);

        ReturnRequest saved = returnRequestRepository.saveAndFlush(returnRequest);

        for (int i = 0; i < Math.min(evidenceCount, evidenceUrls.size()); i++) {
            ReturnRequestEvidence evidence = returnRequestEvidenceRepository.saveAndFlush(ReturnRequestEvidence.builder()
                    .returnRequest(saved)
                    .mediaUrl(evidenceUrls.get(i))
                    .mediaType("IMAGE")
                    .build());
            support.backdate("return_request_evidences", "created_at", evidence.getId(), createdAt.plusHours(1));
        }

        support.backdate("return_requests", "created_at", saved.getId(), createdAt);
        support.backdate("return_requests", "updated_at", saved.getId(), createdAt);
        saved.setCreatedAt(createdAt);
        return saved;
    }

    private void updateItemReturnStatus(ReturnRequest returnRequest, String status) {
        if (returnRequest.getItems() == null) {
            return;
        }
        for (ReturnRequestItem item : returnRequest.getItems()) {
            OrderItem orderItem = item.getOrderItem();
            orderItem.setReturnStatus(status);
            orderItemRepository.save(orderItem);
        }
    }
}
