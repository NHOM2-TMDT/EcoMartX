package com.ecomart.config.seed;

import com.ecomart.entity.Order;

import java.util.List;

/**
 * Bộ 10 đơn hàng "kịch bản" giúp mọi màn hình đều có ví dụ đặc biệt.
 *
 * <ul>
 *     <li>{@code deliveryFailed}: giao thất bại → hủy đơn → hoàn tiền.</li>
 *     <li>{@code retryPayment}: thanh toán lỗi rồi thử lại thành công (2 giao dịch).</li>
 *     <li>{@code failedPayment}: đơn online đang chờ với giao dịch lỗi.</li>
 *     <li>7 đơn còn lại: nền cho 7 trạng thái đổi trả/bảo hành khác nhau.</li>
 * </ul>
 */
public record DemoScenarioOrders(
        Order deliveryFailed,
        Order retryPayment,
        Order failedPayment,
        Order returnPendingRefund,
        Order returnApprovedExchange,
        Order returnRejectedWarranty,
        Order returnReturningRefund,
        Order returnQcPassedWarranty,
        Order returnCompletedRefund,
        Order returnQcFailedRefund
) {

    public List<Order> all() {
        return List.of(deliveryFailed, retryPayment, failedPayment, returnPendingRefund,
                returnApprovedExchange, returnRejectedWarranty, returnReturningRefund,
                returnQcPassedWarranty, returnCompletedRefund, returnQcFailedRefund);
    }
}
