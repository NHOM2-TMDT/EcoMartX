package com.ecomart.service.impl;

import com.ecomart.dto.request.CreateReturnRequest;
import com.ecomart.dto.request.MarkReturningRequest;
import com.ecomart.dto.request.RefundRequest;
import com.ecomart.dto.response.EvidenceImageResponse;
import com.ecomart.dto.response.PageResponse;
import com.ecomart.dto.response.RefundResponse;
import com.ecomart.dto.response.ReturnResponse;
import com.ecomart.dto.response.ShipmentResponse;
import com.ecomart.entity.*;
import com.ecomart.entity.enums.*;
import com.ecomart.exception.BadRequestException;
import com.ecomart.exception.ConflictException;
import com.ecomart.exception.ForbiddenException;
import com.ecomart.exception.ResourceNotFoundException;
import com.ecomart.exception.UnprocessableEntityException;
import com.ecomart.repository.*;
import com.ecomart.service.ReturnService;
import com.ecomart.service.media.MediaStorageService;
import com.ecomart.service.media.StoredEvidence;
import com.ecomart.service.shipping.ShippingProviderAdapter;
import com.ecomart.service.shipping.ShippingQuote;
import com.ecomart.service.shipping.ShippingQuoteRequest;
import com.ecomart.specification.ReturnRequestSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Return & manual refund — Phase 3 (docs/08 §2.1, §4.2, §6.1/§6.2).
 * <p>Quyết định đã chốt cho MVP:
 * <ul>
 *   <li>Hạn mức refund = unitPrice × requestedQuantity (pro-rata lineTotal,
 *       không hoàn shipping fee).</li>
 *   <li>Replacement: REPLACED ngay khi shipment thay thế được tạo (CREATED) —
 *       provisional, chờ PO chốt (RET-12).</li>
 *   <li>Phí shipment thay thế = 0 (mock), provisional theo open decision.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class ReturnServiceImpl implements ReturnService {

    private static final long RETURN_DEADLINE_DAYS = 7; // RET-03
    private static final int MAX_EVIDENCE_PER_REQUEST = 5;

    private final OrderItemRepository orderItemRepository;
    private final OrderRepository orderRepository;
    private final ReturnRequestRepository returnRequestRepository;
    private final RefundRepository refundRepository;
    private final EvidenceImageRepository evidenceImageRepository;
    private final InventoryRepository inventoryRepository;
    private final ShipmentRepository shipmentRepository;
    private final MediaStorageService mediaStorageService;
    private final ShippingProviderAdapter shippingProviderAdapter;

    // ==========================================
    // CUSTOMER
    // ==========================================

    @Override
    @Transactional
    public ReturnResponse createReturn(Long userId, Long orderId, CreateReturnRequest request) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại với ID: " + orderId));

        if (!order.getUser().getId().equals(userId)) {
            throw new ForbiddenException("Bạn không có quyền thao tác trên đơn hàng này");
        }

        // RET-02: chỉ đơn COMPLETED mới mở eligibility return
        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new ConflictException("Chỉ có thể yêu cầu trả hàng cho đơn hàng đã hoàn thành (COMPLETED)");
        }

        LocalDateTime completedAt = order.getCompletedAt();
        if (completedAt == null) {
            throw new ConflictException("Đơn hàng chưa có mốc hoàn thành (completedAt)");
        }

        // RET-03: trong 7 ngày lịch kể từ completedAt
        if (completedAt.plusDays(RETURN_DEADLINE_DAYS).isBefore(LocalDateTime.now())) {
            throw new UnprocessableEntityException(
                    "Đã quá " + RETURN_DEADLINE_DAYS + " ngày kể từ khi đơn hoàn thành, không thể yêu cầu trả hàng");
        }

        // RET-06: OTHER bắt buộc description
        if (request.getReason() == ReturnReason.OTHER && !StringUtils.hasText(request.getDescription())) {
            throw new BadRequestException("Vui lòng mô tả chi tiết lý do trả hàng");
        }

        // RET-05: lock OrderItem, chống hai request đồng thời vượt quantity
        OrderItem item = orderItemRepository.findByIdWithLock(request.getOrderItemId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Sản phẩm trong đơn không tồn tại với ID: " + request.getOrderItemId()));

        if (!item.getOrder().getId().equals(orderId)) {
            throw new BadRequestException("Sản phẩm không thuộc đơn hàng này");
        }

        int requested = request.getRequestedQuantity();
        int activeSum = returnRequestRepository.sumActiveRequestedQuantity(item.getId());
        if (activeSum + requested > item.getQuantity()) {
            throw new UnprocessableEntityException(
                    "Tổng số lượng trả hàng vượt quá số lượng đã mua (còn có thể trả: "
                            + Math.max(0, item.getQuantity() - activeSum) + ")");
        }

        // RET-07: ít nhất một evidence thuộc quyền sở hữu, chưa được attach
        List<String> keys = request.getEvidenceKeys();
        if (keys == null || keys.isEmpty()) {
            throw new BadRequestException("Phải có ít nhất một ảnh bằng chứng");
        }
        if (keys.size() > MAX_EVIDENCE_PER_REQUEST) {
            throw new BadRequestException("Tối đa " + MAX_EVIDENCE_PER_REQUEST + " ảnh bằng chứng cho mỗi yêu cầu");
        }
        List<String> uniqueKeys = keys.stream().distinct().toList();
        for (String key : uniqueKeys) {
            if (!mediaStorageService.isOwnedBy(userId, key)) {
                throw new ForbiddenException("Ảnh bằng chứng không thuộc quyền sở hữu của bạn: " + key);
            }
            if (evidenceImageRepository.existsByStorageKey(key)) {
                throw new ConflictException("Ảnh bằng chứng đã được sử dụng cho yêu cầu khác");
            }
        }

        ReturnRequest returnRequest = ReturnRequest.builder()
                .orderItem(item)
                .user(order.getUser())
                .requestedQuantity(requested)
                .reason(request.getReason())
                .description(request.getDescription())
                .status(ReturnRequestStatus.REQUESTED)
                .requestedAt(LocalDateTime.now())
                .build();
        ReturnRequest saved = returnRequestRepository.save(returnRequest);

        int displayOrder = 0;
        for (String key : uniqueKeys) {
            StoredEvidence stored = mediaStorageService.getOwnedEvidence(userId, key)
                    .orElseThrow(() -> new ForbiddenException("Ảnh bằng chứng không hợp lệ: " + key));
            EvidenceImage evidence = EvidenceImage.builder()
                    .storageKey(stored.storageKey())
                    .url(stored.url())
                    .requestType(EvidenceRequestType.RETURN)
                    .returnRequest(saved)
                    .displayOrder(displayOrder++)
                    .build();
            evidenceImageRepository.save(evidence);
            mediaStorageService.markAttached(key);
        }

        return mapToReturnResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReturnResponse> getOrderReturns(Long userId, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng không tồn tại với ID: " + orderId));

        if (!order.getUser().getId().equals(userId)) {
            throw new ForbiddenException("Bạn không có quyền truy cập đơn hàng này");
        }

        return returnRequestRepository.findByOrderItem_Order_IdOrderByRequestedAtDesc(orderId).stream()
                .map(this::mapToReturnResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ReturnResponse getReturnDetail(Long userId, Long returnRequestId) {
        ReturnRequest returnRequest = findReturnRequest(returnRequestId);

        if (!returnRequest.getUser().getId().equals(userId)) {
            throw new ForbiddenException("Bạn không có quyền truy cập yêu cầu này");
        }

        return mapToReturnResponse(returnRequest);
    }

    @Override
    @Transactional
    public ReturnResponse markReturning(Long userId, Long returnRequestId, MarkReturningRequest request) {
        ReturnRequest returnRequest = findReturnRequest(returnRequestId);

        if (!returnRequest.getUser().getId().equals(userId)) {
            throw new ForbiddenException("Bạn không có quyền thao tác trên yêu cầu này");
        }

        if (returnRequest.getStatus() != ReturnRequestStatus.APPROVED) {
            throw new ConflictException("Chỉ có thể xác nhận đã gửi hàng trả khi yêu cầu được duyệt (APPROVED)");
        }

        String code = request.getReturnTrackingCode();
        returnRequest.setReturnTrackingCode(code != null && !code.isBlank() ? code.trim() : null);
        returnRequest.setStatus(ReturnRequestStatus.RETURNING);

        return mapToReturnResponse(returnRequestRepository.save(returnRequest));
    }

    // ==========================================
    // ADMIN / MANAGER OPERATIONS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ReturnResponse> getAdminReturns(
            int page,
            int pageSize,
            ReturnRequestStatus status,
            String keyword
    ) {
        Pageable pageable = PageRequest.of(Math.max(0, page - 1), pageSize,
                Sort.by(Sort.Direction.DESC, "requestedAt"));
        Specification<ReturnRequest> spec = ReturnRequestSpecification.filterAdminReturns(status, keyword);
        Page<ReturnRequest> result = returnRequestRepository.findAll(spec, pageable);

        List<ReturnResponse> items = result.getContent().stream()
                .map(this::mapToReturnResponse)
                .toList();
        return PageResponse.from(items, result);
    }

    @Override
    @Transactional(readOnly = true)
    public ReturnResponse getAdminReturnDetail(Long returnRequestId) {
        return mapToReturnResponse(findReturnRequest(returnRequestId));
    }

    @Override
    @Transactional
    public ReturnResponse approve(Long returnRequestId, String decisionNote) {
        ReturnRequest returnRequest = findReturnRequest(returnRequestId);

        if (returnRequest.getStatus() != ReturnRequestStatus.REQUESTED) {
            throw new ConflictException("Chỉ có thể duyệt yêu cầu ở trạng thái Chờ duyệt (REQUESTED)");
        }

        returnRequest.setStatus(ReturnRequestStatus.APPROVED);
        returnRequest.setDecisionNote(decisionNote);
        returnRequest.setApprovedAt(LocalDateTime.now());

        return mapToReturnResponse(returnRequestRepository.save(returnRequest));
    }

    @Override
    @Transactional
    public ReturnResponse reject(Long returnRequestId, String decisionNote) {
        ReturnRequest returnRequest = findReturnRequest(returnRequestId);

        if (returnRequest.getStatus() != ReturnRequestStatus.REQUESTED) {
            throw new ConflictException("Chỉ có thể từ chối yêu cầu ở trạng thái Chờ duyệt (REQUESTED)");
        }

        if (!StringUtils.hasText(decisionNote)) {
            throw new BadRequestException("Bắt buộc ghi lý do từ chối (decisionNote)");
        }

        returnRequest.setStatus(ReturnRequestStatus.REJECTED);
        returnRequest.setDecisionNote(decisionNote);
        returnRequest.setResolvedAt(LocalDateTime.now());

        return mapToReturnResponse(returnRequestRepository.save(returnRequest));
    }

    @Override
    @Transactional
    public ReturnResponse receive(Long returnRequestId) {
        ReturnRequest returnRequest = findReturnRequest(returnRequestId);

        if (returnRequest.getStatus() != ReturnRequestStatus.RETURNING) {
            throw new ConflictException("Chỉ có thể xác nhận kho nhận hàng khi khách đã gửi hàng trả (RETURNING)");
        }

        // RET-09: guard idempotent — chỉ cộng tồn kho một lần
        if (returnRequest.getStockRestoredAt() != null) {
            throw new ConflictException("Tồn kho đã được cộng cho yêu cầu này trước đó");
        }

        Inventory inventory = inventoryRepository.findByProductIdWithLock(
                        returnRequest.getOrderItem().getProduct().getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy thông tin tồn kho của sản phẩm: "
                                + returnRequest.getOrderItem().getProductName()));
        inventory.setQuantity(inventory.getQuantity() + returnRequest.getRequestedQuantity());
        inventoryRepository.save(inventory);

        LocalDateTime now = LocalDateTime.now();
        returnRequest.setStatus(ReturnRequestStatus.RECEIVED);
        returnRequest.setReceivedAt(now);
        returnRequest.setStockRestoredAt(now);

        return mapToReturnResponse(returnRequestRepository.save(returnRequest));
    }

    @Override
    @Transactional
    public ReturnResponse createOrCompleteRefund(Long returnRequestId, RefundRequest request, Long operatorId) {
        ReturnRequest returnRequest = findReturnRequest(returnRequestId);

        if (returnRequest.getStatus() != ReturnRequestStatus.RECEIVED) {
            throw new ConflictException("Chỉ có thể hoàn tiền khi kho đã nhận hàng (RECEIVED)");
        }

        // RET-10: không đồng thời tạo refund và replacement cho cùng quantity
        if (returnRequest.getReplacementShipment() != null) {
            throw new ConflictException("Yêu cầu này đã chọn thay thế hàng (RET-10)");
        }

        Refund refund = refundRepository.findByReturnRequestId(returnRequestId).orElse(null);
        if (refund != null && refund.getStatus() == RefundStatus.COMPLETED) {
            throw new ConflictException("Hoàn tiền đã hoàn tất — chỉ được set COMPLETED một lần (RET-11)");
        }

        // Hạn mức: pro-rata lineTotal theo số lượng trả (quyết định đã chốt)
        BigDecimal ceiling = returnRequest.getOrderItem().getUnitPrice()
                .multiply(BigDecimal.valueOf(returnRequest.getRequestedQuantity()));
        if (request.getAmount().compareTo(ceiling) > 0) {
            throw new UnprocessableEntityException(
                    "Số tiền hoàn vượt quá hạn mức cho phép (tối đa " + ceiling.toPlainString() + ")");
        }

        LocalDateTime now = LocalDateTime.now();
        if (refund == null) {
            refund = Refund.builder()
                    .returnRequest(returnRequest)
                    .amount(request.getAmount())
                    .status(RefundStatus.PENDING)
                    .method(request.getMethod())
                    .externalReference(request.getExternalReference())
                    .note(request.getNote())
                    .build();
        } else {
            refund.setAmount(request.getAmount());
            refund.setMethod(request.getMethod());
            if (request.getExternalReference() != null) {
                refund.setExternalReference(request.getExternalReference().trim());
            }
            if (request.getNote() != null) {
                refund.setNote(request.getNote());
            }
        }

        if (Boolean.TRUE.equals(request.getComplete())) {
            if (refund.getStatus() != RefundStatus.PENDING) {
                throw new ConflictException("Chỉ có thể hoàn tất refund đang ở trạng thái PENDING");
            }
            refund.setStatus(RefundStatus.COMPLETED);
            refund.setProcessedByUser(User.builder().id(operatorId).build());
            refund.setProcessedAt(now);
            returnRequest.setStatus(ReturnRequestStatus.REFUNDED);
            returnRequest.setResolvedAt(now);
        }

        refundRepository.save(refund);
        returnRequestRepository.save(returnRequest);

        return mapToReturnResponse(returnRequest);
    }

    @Override
    @Transactional
    public ReturnResponse replace(Long returnRequestId) {
        ReturnRequest returnRequest = findReturnRequest(returnRequestId);

        if (returnRequest.getStatus() != ReturnRequestStatus.RECEIVED) {
            throw new ConflictException("Chỉ có thể thay thế hàng khi kho đã nhận hàng (RECEIVED)");
        }

        // RET-10: không đồng thời refund và replacement
        if (refundRepository.findByReturnRequestId(returnRequestId).isPresent()) {
            throw new ConflictException("Yêu cầu này đã tạo hoàn tiền (RET-10)");
        }

        OrderItem orderItem = returnRequest.getOrderItem();
        Inventory inventory = inventoryRepository.findByProductIdWithLock(orderItem.getProduct().getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy thông tin tồn kho của sản phẩm: " + orderItem.getProductName()));

        // RET-12: hết hàng → không thể REPLACED
        if (inventory.getQuantity() < returnRequest.getRequestedQuantity()) {
            throw new UnprocessableEntityException(
                    "Không đủ tồn kho để thay thế (còn " + inventory.getQuantity()
                            + ", cần " + returnRequest.getRequestedQuantity() + ")");
        }
        inventory.setQuantity(inventory.getQuantity() - returnRequest.getRequestedQuantity());
        inventoryRepository.save(inventory);

        // Replacement shipment phí 0 (mock) — provisional
        ShippingQuote quote = shippingProviderAdapter.quote(
                new ShippingQuoteRequest(null, BigDecimal.ZERO));
        Shipment replacement = Shipment.builder()
                .order(orderItem.getOrder())
                .shipmentType(ShipmentType.REPLACEMENT)
                .provider(quote.provider())
                .shippingFee(BigDecimal.ZERO)
                .status(ShipmentStatus.CREATED)
                .estimatedDeliveryAt(quote.estimatedDeliveryAt())
                .build();
        Shipment savedReplacement = shipmentRepository.save(replacement);

        LocalDateTime now = LocalDateTime.now();
        returnRequest.setReplacementShipment(savedReplacement);
        returnRequest.setStatus(ReturnRequestStatus.REPLACED);
        returnRequest.setResolvedAt(now);

        return mapToReturnResponse(returnRequestRepository.save(returnRequest));
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private ReturnRequest findReturnRequest(Long returnRequestId) {
        return returnRequestRepository.findById(returnRequestId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Yêu cầu trả hàng không tồn tại với ID: " + returnRequestId));
    }

    private ReturnResponse mapToReturnResponse(ReturnRequest returnRequest) {
        OrderItem orderItem = returnRequest.getOrderItem();
        Order order = orderItem.getOrder();

        List<EvidenceImageResponse> evidenceResponses = evidenceImageRepository
                .findByReturnRequestId(returnRequest.getId()).stream()
                .map(image -> EvidenceImageResponse.builder()
                        .id(image.getId())
                        .storageKey(image.getStorageKey())
                        .url(image.getUrl())
                        .displayOrder(image.getDisplayOrder())
                        .build())
                .toList();

        RefundResponse refundResponse = refundRepository.findByReturnRequestId(returnRequest.getId())
                .map(this::mapToRefundResponse)
                .orElse(null);

        Shipment replacementShipment = returnRequest.getReplacementShipment();
        ShipmentResponse replacementResponse = replacementShipment != null
                ? mapToShipmentResponse(replacementShipment)
                : null;

        return ReturnResponse.builder()
                .id(returnRequest.getId())
                .orderId(order.getId())
                .orderCode(order.getOrderCode())
                .orderItemId(orderItem.getId())
                .productName(orderItem.getProductName())
                .productImageUrl(getPrimaryImageUrl(orderItem.getProduct()))
                .unitPrice(orderItem.getUnitPrice())
                .requestedQuantity(returnRequest.getRequestedQuantity())
                .reason(returnRequest.getReason())
                .description(returnRequest.getDescription())
                .status(returnRequest.getStatus())
                .decisionNote(returnRequest.getDecisionNote())
                .returnTrackingCode(returnRequest.getReturnTrackingCode())
                .requestedAt(returnRequest.getRequestedAt())
                .approvedAt(returnRequest.getApprovedAt())
                .receivedAt(returnRequest.getReceivedAt())
                .resolvedAt(returnRequest.getResolvedAt())
                .stockRestoredAt(returnRequest.getStockRestoredAt())
                .evidenceImages(evidenceResponses)
                .refund(refundResponse)
                .replacementShipmentId(replacementShipment != null ? replacementShipment.getId() : null)
                .replacementShipment(replacementResponse)
                .build();
    }

    private RefundResponse mapToRefundResponse(Refund refund) {
        String processedBy = refund.getProcessedByUser() != null
                ? refund.getProcessedByUser().getFullName()
                : null;
        return RefundResponse.builder()
                .id(refund.getId())
                .returnRequestId(refund.getReturnRequest().getId())
                .amount(refund.getAmount())
                .status(refund.getStatus())
                .method(refund.getMethod())
                .externalReference(refund.getExternalReference())
                .note(refund.getNote())
                .processedByUserName(processedBy)
                .processedAt(refund.getProcessedAt())
                .createdAt(refund.getCreatedAt())
                .updatedAt(refund.getUpdatedAt())
                .build();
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