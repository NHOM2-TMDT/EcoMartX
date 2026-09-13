package com.ecomart.config.seed;

import com.ecomart.entity.Order;
import com.ecomart.entity.ReturnRequest;
import com.ecomart.entity.ShippingLog;
import com.ecomart.entity.ShippingOrder;
import com.ecomart.entity.enums.FeeBearer;
import com.ecomart.entity.enums.PaymentMethod;
import com.ecomart.entity.enums.ShippingCarrier;
import com.ecomart.entity.enums.ShippingStatus;
import com.ecomart.entity.enums.ShippingType;
import com.ecomart.repository.ShippingLogRepository;
import com.ecomart.repository.ShippingOrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.ecomart.config.seed.DemoSeedSupport.HUB_LOCATIONS;
import static com.ecomart.config.seed.DemoSeedSupport.SENDER_ADDRESS;
import static com.ecomart.config.seed.DemoSeedSupport.SENDER_NAME;
import static com.ecomart.config.seed.DemoSeedSupport.SENDER_PHONE;

/**
 * Seeder domain VẬN ĐƠN: vận đơn giao hàng (FORWARD) kèm hành trình theo từng bước, cùng vận đơn
 * thu hồi (REVERSE) cho yêu cầu đổi trả. Bao gồm một kịch bản giao thất bại → hoàn về kho.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DemoShippingSeeder {

    private final ShippingOrderRepository shippingOrderRepository;
    private final ShippingLogRepository shippingLogRepository;
    private final DemoSeedSupport support;
    private final DemoSeedContext context;

    public void seed() {
        if (context.isSkipped()) {
            return;
        }

        Random rnd = support.newRandom();
        Order deliveryFailedOrder = context.getDeliveryFailedOrder();

        for (Order order : context.getOrders()) {
            if (deliveryFailedOrder != null && order.getId().equals(deliveryFailedOrder.getId())) {
                createShippingWithTimeline(order, ShippingStatus.RETURNED_TO_SENDER, true, rnd);
                continue;
            }

            switch (order.getStatus()) {
                case COMPLETED -> createShippingWithTimeline(order, ShippingStatus.DELIVERED, false, rnd);
                case CONFIRMED -> {
                    int r = rnd.nextInt(100);
                    ShippingStatus status = r < 60 ? ShippingStatus.DELIVERING
                            : (r < 85 ? ShippingStatus.PICKING : ShippingStatus.READY_TO_PICK);
                    createShippingWithTimeline(order, status, false, rnd);
                }
                case CANCELLED -> {
                    if (rnd.nextInt(100) < 60) {
                        createShippingWithTimeline(order, ShippingStatus.CANCELLED, false, rnd);
                    }
                }
                default -> {
                    // PENDING: chưa tạo vận đơn, đúng với luồng nghiệp vụ.
                }
            }
        }

        log.info("[Demo Seed][Shipping] {} vận đơn, {} dòng hành trình.",
                shippingOrderRepository.count(), shippingLogRepository.count());
    }

    /** Vận đơn thu hồi (REVERSE) gắn với yêu cầu đổi trả — được DemoReturnSeeder gọi tới. */
    public ShippingOrder createReverseShipping(ReturnRequest returnRequest, Order order, ShippingStatus status) {
        LocalDateTime base = LocalDateTime.now().minusDays(8);
        ShippingCarrier carrier = ShippingCarrier.GHN;

        ShippingOrder reverse = ShippingOrder.builder()
                .trackingNumber(support.nextTrackingNumber(carrier, base.toLocalDate()).replace("ECO-", "RTN-"))
                .order(order)
                .returnRequest(returnRequest)
                .shippingType(ShippingType.REVERSE)
                .carrier(carrier)
                .status(status)
                .senderName(order.getRecipientName())
                .senderPhone(order.getRecipientPhone())
                .senderAddress(order.getDeliveryAddress())
                .receiverName(SENDER_NAME)
                .receiverPhone(SENDER_PHONE)
                .receiverAddress(SENDER_ADDRESS)
                .shippingFee(BigDecimal.valueOf(30000))
                .feeBearer(FeeBearer.SHOP)
                .codAmount(BigDecimal.ZERO)
                .estimatedDeliveryAt(base.plusDays(4))
                .pickedAt(base.plusDays(1))
                .deliveredAt(null)
                .build();
        ShippingOrder saved = shippingOrderRepository.saveAndFlush(reverse);
        support.backdate("shipping_orders", "created_at", saved.getId(), base);
        saved.setCreatedAt(base);

        persistShippingLogs(saved,
                List.of(ShippingStatus.READY_TO_PICK, ShippingStatus.PICKING, ShippingStatus.DELIVERING),
                List.of(base.plusHours(6), base.plusDays(1), base.plusDays(2)),
                List.of("Địa chỉ khách hàng", "Địa chỉ khách hàng", HUB_LOCATIONS.get(1)),
                List.of("Yêu cầu thu hồi hàng đã được tiếp nhận, chờ bưu tá tới lấy.",
                        "Bưu tá đã lấy được kiện hàng hoàn từ khách.",
                        "Kiện hàng hoàn đang trên đường về Kho Tổng EcoMart."));
        return saved;
    }

    private void createShippingWithTimeline(Order order, ShippingStatus status, boolean deliveryFailed, Random rnd) {
        ShippingCarrier carrier = support.nextCarrier();
        LocalDateTime base = order.getOrderedAt() != null ? order.getOrderedAt() : LocalDateTime.now().minusDays(5);
        BigDecimal shippingFee = support.nextShippingFee();
        BigDecimal codAmount = order.getPaymentMethod() == PaymentMethod.COD && status == ShippingStatus.DELIVERED
                ? order.getTotalAmount()
                : BigDecimal.ZERO;

        ShippingOrder shipping = ShippingOrder.builder()
                .trackingNumber(support.nextTrackingNumber(carrier, base.toLocalDate()))
                .order(order)
                .shippingType(ShippingType.FORWARD)
                .carrier(carrier)
                .status(status)
                .senderName(SENDER_NAME)
                .senderPhone(SENDER_PHONE)
                .senderAddress(SENDER_ADDRESS)
                .receiverName(order.getRecipientName())
                .receiverPhone(order.getRecipientPhone())
                .receiverAddress(order.getDeliveryAddress())
                .shippingFee(shippingFee)
                .feeBearer(FeeBearer.SHOP)
                .codAmount(codAmount)
                .estimatedDeliveryAt(base.plusDays(3))
                .pickedAt(status == ShippingStatus.READY_TO_PICK ? null : base.plusHours(6))
                .deliveredAt(status == ShippingStatus.DELIVERED
                        ? (order.getCompletedAt() != null ? order.getCompletedAt() : base.plusDays(2))
                        : null)
                .build();
        ShippingOrder saved = shippingOrderRepository.saveAndFlush(shipping);
        support.backdate("shipping_orders", "created_at", saved.getId(), base.plusMinutes(30));
        saved.setCreatedAt(base.plusMinutes(30));

        List<LocalDateTime> logTimes = new ArrayList<>();
        List<ShippingStatus> logStatuses = new ArrayList<>();
        List<String> logLocations = new ArrayList<>();
        List<String> logNotes = new ArrayList<>();

        logStatuses.add(ShippingStatus.READY_TO_PICK);
        logTimes.add(base.plusHours(1));
        logLocations.add(HUB_LOCATIONS.get(0));
        logNotes.add("Đơn hàng đã được tiếp nhận và đóng gói sinh thái (carton tái chế, không bọc ni-lông).");

        if (deliveryFailed) {
            logStatuses.add(ShippingStatus.PICKING);
            logTimes.add(base.plusHours(5));
            logLocations.add(HUB_LOCATIONS.get(0));
            logNotes.add("Bưu tá EcoMart đã lấy kiện hàng và khởi hành.");

            logStatuses.add(ShippingStatus.DELIVERING);
            logTimes.add(base.plusDays(1));
            logLocations.add(HUB_LOCATIONS.get(1));
            logNotes.add("Kiện hàng đang được luân chuyển tới bưu cục phát gần bạn nhất.");

            logStatuses.add(ShippingStatus.DELIVERY_FAILED);
            logTimes.add(base.plusDays(3));
            logLocations.add("Địa chỉ người nhận");
            logNotes.add("Giao hàng không thành công: khách hàng từ chối nhận hàng.");

            logStatuses.add(ShippingStatus.RETURNED_TO_SENDER);
            logTimes.add(base.plusDays(5));
            logLocations.add(HUB_LOCATIONS.get(0));
            logNotes.add("Kiện hàng đã hoàn về Kho Tổng EcoMart. Đơn hàng được hủy và hoàn tiền cho khách.");
        } else if (status == ShippingStatus.DELIVERED) {
            LocalDateTime deliveredAt = saved.getDeliveredAt() != null ? saved.getDeliveredAt() : base.plusDays(2);
            logStatuses.add(ShippingStatus.PICKING);
            logTimes.add(base.plusHours(4));
            logLocations.add(HUB_LOCATIONS.get(0));
            logNotes.add("Bưu tá EcoMart đã lấy kiện hàng, sẵn sàng luân chuyển.");

            logStatuses.add(ShippingStatus.ARRIVED_AT_LOCAL_HUB);
            logTimes.add(base.plusDays(1));
            logLocations.add(HUB_LOCATIONS.get(2));
            logNotes.add("Kiện hàng đã tới bưu cục phát và được phân tuyến giao.");

            logStatuses.add(ShippingStatus.DELIVERING);
            logTimes.add(base.plusDays(1).plusHours(6));
            logLocations.add(HUB_LOCATIONS.get(2));
            logNotes.add("Bưu tá đang giao hàng, dự kiến tới trong ngày.");

            logStatuses.add(ShippingStatus.DELIVERED);
            logTimes.add(deliveredAt);
            logLocations.add("Địa chỉ người nhận");
            logNotes.add("Giao hàng thành công. Khách hàng đã nhận đủ sản phẩm.");
        } else if (status == ShippingStatus.CANCELLED) {
            logStatuses.add(ShippingStatus.CANCELLED);
            logTimes.add(base.plusHours(8));
            logLocations.add(HUB_LOCATIONS.get(0));
            logNotes.add("Vận đơn bị hủy theo yêu cầu hủy đơn hàng của khách/ban quản trị.");
        } else {
            if (status == ShippingStatus.PICKING || status == ShippingStatus.ARRIVED_AT_LOCAL_HUB
                    || status == ShippingStatus.DELIVERING) {
                logStatuses.add(ShippingStatus.PICKING);
                logTimes.add(base.plusHours(4));
                logLocations.add(HUB_LOCATIONS.get(0));
                logNotes.add("Bưu tá đã lấy kiện hàng tại kho và bắt đầu luân chuyển.");
            }
            if (status == ShippingStatus.ARRIVED_AT_LOCAL_HUB || status == ShippingStatus.DELIVERING) {
                logStatuses.add(ShippingStatus.ARRIVED_AT_LOCAL_HUB);
                logTimes.add(base.plusDays(1));
                logLocations.add(HUB_LOCATIONS.get(2));
                logNotes.add("Kiện hàng đã tới bưu cục phát gần địa chỉ người nhận.");
            }
            if (status == ShippingStatus.DELIVERING) {
                logStatuses.add(ShippingStatus.DELIVERING);
                logTimes.add(base.plusDays(1).plusHours(5));
                logLocations.add(HUB_LOCATIONS.get(2));
                logNotes.add("Bưu tá đang trên đường giao hàng tới khách.");
            }
        }

        persistShippingLogs(saved, logStatuses, logTimes, logLocations, logNotes);
    }

    private void persistShippingLogs(ShippingOrder shipping,
                                     List<ShippingStatus> statuses,
                                     List<LocalDateTime> times,
                                     List<String> locations,
                                     List<String> notes) {
        for (int i = 0; i < statuses.size(); i++) {
            ShippingLog log = shippingLogRepository.saveAndFlush(ShippingLog.builder()
                    .shippingOrder(shipping)
                    .status(statuses.get(i))
                    .location(locations.get(i))
                    .note(notes.get(i))
                    .build());
            support.backdate("shipping_logs", "timestamp", log.getId(), times.get(i));
        }
    }
}
