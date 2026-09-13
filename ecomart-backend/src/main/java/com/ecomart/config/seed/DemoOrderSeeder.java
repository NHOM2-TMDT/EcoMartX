package com.ecomart.config.seed;

import com.ecomart.entity.Address;
import com.ecomart.entity.Order;
import com.ecomart.entity.OrderItem;
import com.ecomart.entity.PaymentTransaction;
import com.ecomart.entity.Product;
import com.ecomart.entity.User;
import com.ecomart.entity.enums.OrderStatus;
import com.ecomart.entity.enums.PaymentGateway;
import com.ecomart.entity.enums.PaymentMethod;
import com.ecomart.entity.enums.PaymentStatus;
import com.ecomart.entity.enums.PaymentTransactionStatus;
import com.ecomart.repository.OrderRepository;
import com.ecomart.repository.PaymentTransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static com.ecomart.config.seed.DemoSeedSupport.MAIN_CUSTOMER_EMAIL;
import static com.ecomart.config.seed.DemoSeedSupport.RISK_CUSTOMER_EMAIL;

/**
 * Seeder domain ĐƠN HÀNG: đơn hàng trải đều các tháng 2026 với đủ 4 trạng thái, dòng hàng,
 * và giao dịch thanh toán (COD/VNPAY/SEPAY, có giao dịch thất bại, hoàn tiền…).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DemoOrderSeeder {

    private final OrderRepository orderRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final DemoSeedSupport support;
    private final DemoSeedContext context;

    public void seed() {
        if (context.isSkipped()) {
            return;
        }

        List<Order> orders = new ArrayList<>(seedBulkOrders());
        DemoScenarioOrders scenarios = seedScenarioOrders();
        orders.addAll(scenarios.all());

        context.getOrders().addAll(orders);
        context.setScenarioOrders(scenarios);
        context.setDeliveryFailedOrder(scenarios.deliveryFailed());

        log.info("[Demo Seed][Order] {} đơn hàng, {} dòng hàng, {} giao dịch thanh toán.",
                orders.size(), orders.stream().mapToInt(o -> o.getItems().size()).sum(),
                paymentTransactionRepository.count());
    }

    // ────────────────────────────────────────────────────────────
    //  Kiểu dữ liệu nội bộ
    // ────────────────────────────────────────────────────────────

    private record ItemDraft(Product product, int quantity) {
    }

    private static final class OrderDraft {
        User user;
        String recipientName;
        String recipientPhone;
        String deliveryAddress;
        LocalDateTime orderedAt;
        OrderStatus status;
        PaymentMethod paymentMethod;
        PaymentStatus paymentStatus = PaymentStatus.UNPAID;
        LocalDateTime confirmedAt;
        LocalDateTime completedAt;
        LocalDateTime cancelledAt;
        String cancellationReason;
        LocalDateTime paidAt;
        boolean extraFailedTransaction;
        final List<ItemDraft> items = new ArrayList<>();
    }

    // ────────────────────────────────────────────────────────────
    //  Đơn hàng sinh theo tháng
    // ────────────────────────────────────────────────────────────

    private List<Order> seedBulkOrders() {
        Random rnd = support.newRandom();
        List<Order> orders = new ArrayList<>();
        List<User> customers = context.getCustomers();
        List<Product> products = context.getSellableProducts();
        LocalDate today = LocalDate.now();
        int year = today.getYear();
        User riskCustomer = customers.stream()
                .filter(u -> RISK_CUSTOMER_EMAIL.equals(u.getEmail()))
                .findFirst()
                .orElse(null);

        int[][] monthlyPlan = {{1, 3}, {2, 4}, {3, 4}, {4, 5}, {5, 5}, {6, 6}, {7, 6}, {8, 8}, {9, 10}};
        List<String> cancellationReasons = support.cancellationReasons();

        for (int[] plan : monthlyPlan) {
            int month = plan[0];
            int count = plan[1];
            int lastDay = month == today.getMonthValue()
                    ? today.getDayOfMonth() - 2  // nhường ngày hôm nay/hôm qua cho các đơn kịch bản
                    : YearMonth.of(year, month).lengthOfMonth();
            if (lastDay < 1) {
                continue;
            }

            for (int i = 0; i < count; i++) {
                LocalDate date = LocalDate.of(year, month, 1 + rnd.nextInt(lastDay));
                long ageDays = ChronoUnit.DAYS.between(date, today);
                OrderStatus status = pickStatus(ageDays, rnd);

                User user = pickCustomer(customers, riskCustomer, status, rnd);
                OrderDraft draft = new OrderDraft();
                draft.user = user;
                draft.recipientName = user.getFullName();
                draft.recipientPhone = user.getPhoneNumber();
                draft.deliveryAddress = support.formatAddress(context.getDefaultAddresses().get(user.getId()));
                draft.orderedAt = date.atTime(8 + rnd.nextInt(13), rnd.nextInt(60));
                draft.status = status;
                draft.paymentMethod = pickPaymentMethod(rnd);

                applyStatusTimeline(draft, cancellationReasons, rnd);

                int itemCount = 1 + rnd.nextInt(4);
                Set<Integer> chosen = new LinkedHashSet<>();
                if (rnd.nextInt(100) < 55) {
                    chosen.add(0);
                }
                if (rnd.nextInt(100) < 40) {
                    chosen.add(1);
                }
                while (chosen.size() < itemCount) {
                    chosen.add(rnd.nextInt(products.size()));
                }
                for (Integer index : chosen) {
                    draft.items.add(new ItemDraft(products.get(index), 1 + rnd.nextInt(3)));
                }

                orders.add(persistOrder(draft));
            }
        }
        return orders;
    }

    private OrderStatus pickStatus(long ageDays, Random rnd) {
        if (ageDays <= 1) {
            return rnd.nextInt(100) < 70 ? OrderStatus.PENDING : OrderStatus.CONFIRMED;
        }
        if (ageDays <= 7) {
            int r = rnd.nextInt(100);
            if (r < 30) {
                return OrderStatus.PENDING;
            }
            return r < 85 ? OrderStatus.CONFIRMED : OrderStatus.CANCELLED;
        }
        if (ageDays <= 30) {
            int r = rnd.nextInt(100);
            if (r < 60) {
                return OrderStatus.COMPLETED;
            }
            return r < 80 ? OrderStatus.CONFIRMED : OrderStatus.CANCELLED;
        }
        return rnd.nextInt(100) < 90 ? OrderStatus.COMPLETED : OrderStatus.CANCELLED;
    }

    private User pickCustomer(List<User> customers, User riskCustomer, OrderStatus status, Random rnd) {
        if (status == OrderStatus.CANCELLED && riskCustomer != null && rnd.nextInt(100) < 55) {
            return riskCustomer;
        }
        // 55% đơn rơi vào nhóm khách hàng thân thiết (5 khách đầu) để báo cáo Top khách hàng có hình dạng rõ ràng.
        if (rnd.nextInt(100) < 55) {
            return customers.get(rnd.nextInt(Math.min(5, customers.size())));
        }
        return customers.get(rnd.nextInt(customers.size()));
    }

    private PaymentMethod pickPaymentMethod(Random rnd) {
        int r = rnd.nextInt(100);
        if (r < 45) {
            return PaymentMethod.COD;
        }
        return r < 75 ? PaymentMethod.VNPAY : PaymentMethod.SEPAY;
    }

    private void applyStatusTimeline(OrderDraft draft, List<String> cancellationReasons, Random rnd) {
        LocalDateTime now = LocalDateTime.now();
        switch (draft.status) {
            case PENDING -> draft.paymentStatus = PaymentStatus.UNPAID;
            case CONFIRMED -> {
                draft.confirmedAt = draft.orderedAt.plusHours(2 + rnd.nextInt(20));
                boolean prepaid = draft.paymentMethod != PaymentMethod.COD && rnd.nextInt(100) < 70;
                if (prepaid) {
                    draft.paymentStatus = PaymentStatus.PAID;
                    draft.paidAt = draft.confirmedAt.minusMinutes(25);
                }
            }
            case COMPLETED -> {
                draft.confirmedAt = draft.orderedAt.plusHours(2 + rnd.nextInt(20));
                LocalDateTime completedAt = draft.confirmedAt.plusHours(24 + rnd.nextInt(72));
                if (!completedAt.isBefore(now)) {
                    completedAt = now.minusHours(6);
                }
                if (completedAt.isBefore(draft.confirmedAt)) {
                    completedAt = draft.confirmedAt.plusHours(4);
                }
                draft.completedAt = completedAt;
                draft.paymentStatus = PaymentStatus.PAID;
                draft.paidAt = draft.paymentMethod == PaymentMethod.COD
                        ? completedAt
                        : draft.confirmedAt.minusMinutes(25);
            }
            default -> {
                draft.confirmedAt = rnd.nextBoolean() ? draft.orderedAt.plusHours(2 + rnd.nextInt(12)) : null;
                draft.cancelledAt = draft.orderedAt.plusHours(2 + rnd.nextInt(40));
                draft.cancellationReason = cancellationReasons.get(rnd.nextInt(cancellationReasons.size()));
                draft.paymentStatus = PaymentStatus.UNPAID;
            }
        }
    }

    // ────────────────────────────────────────────────────────────
    //  Đơn hàng kịch bản
    // ────────────────────────────────────────────────────────────

    /**
     * 10 đơn đặc biệt: giao thất bại + hoàn tiền, giao dịch lỗi rồi thử lại, đơn hôm nay,
     * và 7 đơn nền cho các trạng thái đổi trả/bảo hành.
     */
    private DemoScenarioOrders seedScenarioOrders() {
        Random rnd = support.newRandom();
        LocalDateTime now = LocalDateTime.now();
        List<User> customers = context.getCustomers();
        List<Product> products = context.getSellableProducts();
        Map<Long, Address> addresses = context.getDefaultAddresses();

        User main = customers.stream()
                .filter(u -> MAIN_CUSTOMER_EMAIL.equals(u.getEmail()))
                .findFirst()
                .orElse(customers.get(0));
        User second = customers.stream()
                .filter(u -> !u.getId().equals(main.getId()))
                .findFirst()
                .orElse(main);
        User third = customers.stream()
                .filter(u -> !u.getId().equals(main.getId()) && !u.getId().equals(second.getId()))
                .findFirst()
                .orElse(second);

        // 1. Giao thất bại → hoàn về kho: đơn đã bị hủy, đã hoàn tiền cho khách.
        OrderDraft deliveryFailed = draftFor(main, addresses, now.minusDays(11).withHour(10).withMinute(15),
                OrderStatus.CANCELLED, PaymentMethod.VNPAY);
        deliveryFailed.confirmedAt = deliveryFailed.orderedAt.plusHours(3);
        deliveryFailed.paidAt = deliveryFailed.orderedAt.plusHours(3).plusMinutes(15);
        deliveryFailed.paymentStatus = PaymentStatus.REFUNDED;
        deliveryFailed.cancelledAt = deliveryFailed.orderedAt.plusDays(4);
        deliveryFailed.cancellationReason = "Giao hàng không thành công (Khách hàng từ chối nhận) - hàng đã hoàn về kho";
        deliveryFailed.items.add(new ItemDraft(products.get(0), 1));
        deliveryFailed.items.add(new ItemDraft(products.get(4), 2));

        // 2. Thanh toán thất bại rồi thử lại thành công (2 giao dịch trên cùng đơn).
        OrderDraft retryPayment = draftFor(second, addresses, now.minusDays(20).withHour(14).withMinute(5),
                OrderStatus.COMPLETED, PaymentMethod.SEPAY);
        retryPayment.confirmedAt = retryPayment.orderedAt.plusHours(5);
        retryPayment.completedAt = retryPayment.orderedAt.plusDays(3);
        retryPayment.paidAt = retryPayment.orderedAt.plusHours(1);
        retryPayment.paymentStatus = PaymentStatus.PAID;
        retryPayment.extraFailedTransaction = true;
        retryPayment.items.add(new ItemDraft(products.get(6), 2));
        retryPayment.items.add(new ItemDraft(products.get(9), 3));

        // 3. Đơn online đang chờ nhưng giao dịch đã lỗi (khách bỏ ngang).
        OrderDraft failedPayment = draftFor(third, addresses, now.minusDays(1).withHour(16).withMinute(40),
                OrderStatus.PENDING, PaymentMethod.VNPAY);
        failedPayment.extraFailedTransaction = true;
        failedPayment.items.add(new ItemDraft(products.get(2), 1));

        // 4-6. Đơn của hôm nay để dashboard "đơn gần đây" và bộ lọc trạng thái có dữ liệu.
        OrderDraft todayPendingCod = draftFor(main, addresses, now.minusHours(3), OrderStatus.PENDING, PaymentMethod.COD);
        todayPendingCod.items.add(new ItemDraft(products.get(1), 2));
        todayPendingCod.items.add(new ItemDraft(products.get(3), 1));

        OrderDraft todayPendingSepay = draftFor(third, addresses, now.minusHours(6), OrderStatus.PENDING, PaymentMethod.SEPAY);
        todayPendingSepay.items.add(new ItemDraft(products.get(8), 2));

        OrderDraft todayConfirmed = draftFor(second, addresses, now.minusHours(8), OrderStatus.CONFIRMED, PaymentMethod.COD);
        todayConfirmed.confirmedAt = now.minusHours(5);
        todayConfirmed.items.add(new ItemDraft(products.get(5), 1));
        todayConfirmed.items.add(new ItemDraft(products.get(7), 2));

        // 7-13. Đơn phục vụ 7 kịch bản đổi trả/bảo hành.
        Order returnPendingRefund = completedOrder(main, addresses, now.minusDays(4), products.get(3), 2, products.get(1), 1);
        Order returnApprovedExchange = completedOrder(second, addresses, now.minusDays(12), products.get(9), 2, products.get(4), 1);
        Order returnRejectedWarranty = completedOrder(third, addresses, now.minusDays(45), products.get(10), 1, products.get(8), 1);
        Order returnReturningRefund = completedOrder(main, addresses, now.minusDays(14), products.get(7), 1, products.get(6), 1);
        Order returnQcPassedWarranty = completedOrder(second, addresses, now.minusDays(25), products.get(10), 1, products.get(0), 1);
        Order returnCompletedRefund = completedOrder(third, addresses, now.minusDays(30), products.get(2), 2, products.get(5), 1);
        Order returnQcFailedRefund = completedOrder(main, addresses, now.minusDays(35), products.get(4), 3, products.get(3), 2);

        // Một đơn bổ sung trong tháng hiện tại để biểu đồ doanh thu theo ngày không bị trống.
        OrderDraft recentCompleted = draftFor(second, addresses, now.minusDays(5).withHour(11).withMinute(20),
                OrderStatus.COMPLETED, PaymentMethod.COD);
        recentCompleted.confirmedAt = recentCompleted.orderedAt.plusHours(6);
        recentCompleted.completedAt = now.minusDays(3);
        recentCompleted.paymentStatus = PaymentStatus.PAID;
        recentCompleted.paidAt = recentCompleted.completedAt;
        recentCompleted.items.add(new ItemDraft(products.get(0), 1));
        recentCompleted.items.add(new ItemDraft(products.get(9), 2));

        // Các đơn hàng hôm nay cũng được đưa vào context để vận đơn/đánh giá phủ hết mọi đơn.
        context.getOrders().add(persistOrder(todayConfirmed));
        context.getOrders().add(persistOrder(todayPendingSepay));
        context.getOrders().add(persistOrder(todayPendingCod));
        context.getOrders().add(persistOrder(recentCompleted));

        return new DemoScenarioOrders(
                persistOrder(deliveryFailed),
                persistOrder(retryPayment),
                persistOrder(failedPayment),
                returnPendingRefund,
                returnApprovedExchange,
                returnRejectedWarranty,
                returnReturningRefund,
                returnQcPassedWarranty,
                returnCompletedRefund,
                returnQcFailedRefund);
    }

    private OrderDraft draftFor(User user, Map<Long, Address> addresses,
                                LocalDateTime orderedAt, OrderStatus status, PaymentMethod method) {
        OrderDraft draft = new OrderDraft();
        draft.user = user;
        draft.recipientName = user.getFullName();
        draft.recipientPhone = user.getPhoneNumber();
        draft.deliveryAddress = support.formatAddress(addresses.get(user.getId()));
        draft.orderedAt = orderedAt;
        draft.status = status;
        draft.paymentMethod = method;
        draft.paymentStatus = PaymentStatus.UNPAID;
        return draft;
    }

    private Order completedOrder(User user, Map<Long, Address> addresses, LocalDateTime orderedAt,
                                 Product productA, int quantityA, Product productB, int quantityB) {
        OrderDraft draft = draftFor(user, addresses, orderedAt, OrderStatus.COMPLETED, PaymentMethod.COD);
        draft.confirmedAt = orderedAt.plusHours(4);
        draft.completedAt = orderedAt.plusDays(2);
        draft.paymentStatus = PaymentStatus.PAID;
        draft.paidAt = draft.completedAt;
        draft.items.add(new ItemDraft(productA, quantityA));
        if (quantityB > 0) {
            draft.items.add(new ItemDraft(productB, quantityB));
        }
        return persistOrder(draft);
    }

    // ────────────────────────────────────────────────────────────
    //  Ghi database
    // ────────────────────────────────────────────────────────────

    private Order persistOrder(OrderDraft draft) {
        Order order = Order.builder()
                .user(draft.user)
                .orderCode(support.nextOrderCode(draft.orderedAt))
                .status(draft.status)
                .paymentMethod(draft.paymentMethod)
                .paymentStatus(draft.paymentStatus)
                .totalAmount(BigDecimal.ZERO)
                .recipientName(draft.recipientName)
                .recipientPhone(draft.recipientPhone)
                .deliveryAddress(draft.deliveryAddress)
                .cancellationReason(draft.cancellationReason)
                .confirmedAt(draft.confirmedAt)
                .completedAt(draft.completedAt)
                .cancelledAt(draft.cancelledAt)
                .paidAt(draft.paidAt)
                .build();

        BigDecimal totalAmount = BigDecimal.ZERO;
        List<OrderItem> items = new ArrayList<>();
        for (ItemDraft itemDraft : draft.items) {
            Product product = itemDraft.product();
            BigDecimal lineTotal = product.getSellingPrice().multiply(BigDecimal.valueOf(itemDraft.quantity()));
            totalAmount = totalAmount.add(lineTotal);

            OrderItem item = OrderItem.builder()
                    .order(order)
                    .product(product)
                    .productName(product.getName())
                    .unitPrice(product.getSellingPrice())
                    .quantity(itemDraft.quantity())
                    .lineTotal(lineTotal)
                    .returnStatus("NONE")
                    .build();

            if (draft.status == OrderStatus.COMPLETED && draft.completedAt != null) {
                item.setReturnEligibleUntil(draft.completedAt.plusDays(support.returnDaysFor(product)));
                item.setWarrantyEligibleUntil(draft.completedAt.plusDays(support.warrantyDaysFor(product)));
            }
            items.add(item);
        }

        order.setTotalAmount(totalAmount);
        order.setItems(items);

        Order saved = orderRepository.saveAndFlush(order);
        // ordered_at là @CreationTimestamp nên phải ghi đè bằng SQL native sau khi flush.
        support.backdate("orders", "ordered_at", saved.getId(), draft.orderedAt);
        saved.setOrderedAt(draft.orderedAt);

        persistPaymentTransactions(saved, draft);
        return saved;
    }

    private void persistPaymentTransactions(Order order, OrderDraft draft) {
        if (draft.paymentMethod == PaymentMethod.COD) {
            return;
        }

        PaymentGateway gateway = draft.paymentMethod == PaymentMethod.VNPAY ? PaymentGateway.VNPAY : PaymentGateway.SEPAY;

        if (draft.extraFailedTransaction) {
            PaymentTransaction failed = paymentTransactionRepository.saveAndFlush(PaymentTransaction.builder()
                    .order(order)
                    .paymentRef(support.nextPaymentRef(order.getOrderCode(), "F"))
                    .gateway(gateway)
                    .amount(order.getTotalAmount())
                    .status(PaymentTransactionStatus.FAILED)
                    .rawResponse(gateway == PaymentGateway.VNPAY
                            ? "{\"vnp_ResponseCode\":\"24\",\"vnp_TransactionStatus\":\"02\",\"vnp_Message\":\"Khach hang huy giao dich\"}"
                            : "{\"status\":\"failed\",\"message\":\"Giao dich khong thanh cong\",\"code\":\"403\"}")
                    .build());
            LocalDateTime failedAt = draft.paidAt != null ? draft.orderedAt : draft.orderedAt.plusMinutes(15);
            support.backdate("payment_transactions", "created_at", failed.getId(), failedAt);
        }

        if (draft.paidAt != null) {
            PaymentTransaction success = paymentTransactionRepository.saveAndFlush(PaymentTransaction.builder()
                    .order(order)
                    .paymentRef(support.nextPaymentRef(order.getOrderCode(), "S"))
                    .gateway(gateway)
                    .amount(order.getTotalAmount())
                    .gatewayTransactionNo(support.nextGatewayTransactionNo(gateway))
                    .status(PaymentTransactionStatus.SUCCESS)
                    .rawResponse(gateway == PaymentGateway.VNPAY
                            ? "{\"vnp_ResponseCode\":\"00\",\"vnp_TransactionStatus\":\"00\",\"vnp_Message\":\"Giao dich thanh cong\"}"
                            : "{\"status\":\"success\",\"message\":\"Giao dich thanh cong\",\"code\":\"200\"}")
                    .build());
            support.backdate("payment_transactions", "created_at", success.getId(), draft.paidAt.minusMinutes(5));
        } else if (draft.paymentStatus == PaymentStatus.UNPAID) {
            PaymentTransaction pending = paymentTransactionRepository.saveAndFlush(PaymentTransaction.builder()
                    .order(order)
                    .paymentRef(support.nextPaymentRef(order.getOrderCode(), "P"))
                    .gateway(gateway)
                    .amount(order.getTotalAmount())
                    .status(PaymentTransactionStatus.PENDING)
                    .rawResponse("{\"status\":\"pending\",\"message\":\"Cho khach hang thanh toan\"}")
                    .build());
            support.backdate("payment_transactions", "created_at", pending.getId(), draft.orderedAt.plusMinutes(2));
        }
    }
}
