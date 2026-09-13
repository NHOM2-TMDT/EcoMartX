package com.ecomart.config.seed;

import com.ecomart.entity.Address;
import com.ecomart.entity.Product;
import com.ecomart.entity.enums.AuthProvider;
import com.ecomart.entity.enums.PaymentGateway;
import com.ecomart.entity.enums.ShippingCarrier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tiện ích dùng chung cho {@code DemoDataSeeder}.
 *
 * <p>Hai nhóm trách nhiệm:
 * <ul>
 *     <li>{@link #backdate(String, String, Long, LocalDateTime)}: ghi đè các cột timestamp
 *     được đánh dấu {@code @CreationTimestamp} — Hibernate luôn tự ghi thời điểm hiện tại khi
 *     INSERT và không bao giờ UPDATE lại cột đó, nên muốn dữ liệu demo trải dài nhiều tháng
 *     thì phải cập nhật bằng SQL native ngay sau khi flush.</li>
 *     <li>Fixture dữ liệu mẫu (khách hàng, địa chỉ, bình luận đánh giá, lý do hủy/đổi trả,
 *     tin nhắn liên hệ) để seeder không phình thành một file khổng lồ.</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DemoSeedSupport {

    /** Seed cố định cho Random ⇒ chạy lại luôn ra cùng bộ số liệu, thuận tiện chụp hình demo. */
    public static final long RANDOM_SEED = 20260101L;

    private final JdbcTemplate jdbcTemplate;

    public Random newRandom() {
        return new Random(RANDOM_SEED);
    }

    /**
     * Ghi đè một cột timestamp đã bị Hibernate tự sinh khi INSERT.
     * Chỉ dùng cho các cột {@code updatable = false} để chắc chắn không bị flush sau đó ghi đè lại.
     */
    public void backdate(String table, String column, Long id, LocalDateTime value) {
        if (id == null || value == null) {
            return;
        }
        jdbcTemplate.update("UPDATE " + table + " SET " + column + " = ? WHERE id = ?", value, id);
    }

    // ────────────────────────────────────────────────────────────
    //  Fixture
    // ────────────────────────────────────────────────────────────

    public record DemoPerson(
            String fullName,
            String email,
            String phone,
            LocalDate joinedOn,
            boolean active,
            boolean emailVerified,
            AuthProvider provider,
            String avatarUrl
    ) {
    }

    public record DemoAddress(
            String detail,
            String ward,
            String district,
            String province
    ) {
    }

    public List<DemoPerson> people() {
        return List.of(
                new DemoPerson("Nguyễn Văn An", "an.nguyen@gmail.com", "0903123456",
                        LocalDate.of(2026, 1, 5), true, true, AuthProvider.LOCAL, null),
                new DemoPerson("Trần Thị Mai", "mai.tran@gmail.com", "0912765432",
                        LocalDate.of(2026, 1, 19), true, true, AuthProvider.LOCAL, null),
                new DemoPerson("Lê Hoàng Nam", "nam.le@yahoo.com", "0988112233",
                        LocalDate.of(2026, 2, 2), true, true, AuthProvider.LOCAL, null),
                new DemoPerson("Phạm Thu Hà", "ha.pham@gmail.com", "0934556677",
                        LocalDate.of(2026, 2, 16), true, true, AuthProvider.LOCAL, null),
                new DemoPerson("Võ Minh Tuấn", "tuan.vo@gmail.com", "0909224466",
                        LocalDate.of(2026, 3, 3), true, true, AuthProvider.LOCAL, null),
                new DemoPerson("Đặng Thùy Linh", "linh.dang@gmail.com", "0977335511",
                        LocalDate.of(2026, 3, 21), true, true, AuthProvider.LOCAL, null),
                new DemoPerson("Bùi Quốc Bảo", "bao.bui@outlook.com", "0945667788",
                        LocalDate.of(2026, 4, 8), true, true, AuthProvider.LOCAL, null),
                new DemoPerson("Hoàng Ngọc Lan", "lan.hoang@gmail.com", "0968123999",
                        LocalDate.of(2026, 4, 25), true, true, AuthProvider.LOCAL, null),
                new DemoPerson("Ngô Thanh Tùng", "tung.ngo@gmail.com", "0913888777",
                        LocalDate.of(2026, 5, 12), true, true, AuthProvider.LOCAL, null),
                new DemoPerson("Đỗ Khánh Vy", "vy.do@gmail.com", "0936112244",
                        LocalDate.of(2026, 6, 1), true, true, AuthProvider.LOCAL, null),
                new DemoPerson("Trần Minh Quân", "quan.tran@outlook.com", "0982776655",
                        LocalDate.of(2026, 6, 20), true, true, AuthProvider.LOCAL, null),
                new DemoPerson("Lý Phương Thảo", "thao.ly@gmail.com", "0905443322",
                        LocalDate.of(2026, 7, 9), true, true, AuthProvider.LOCAL, null),
                new DemoPerson("Dương Hữu Phước", "phuoc.duong@facebook.com", "0921445566",
                        LocalDate.of(2026, 7, 28), false, true, AuthProvider.FACEBOOK,
                        "https://images.unsplash.com/photo-1524504388940-b1c1722653e1?w=200"),
                new DemoPerson("Cao Thị Yến", "yen.cao@gmail.com", "0977554433",
                        LocalDate.of(2026, 8, 15), true, false, AuthProvider.LOCAL, null),
                new DemoPerson("Hồ Anh Kiệt", "kiet.ho@gmail.com", "0918223344",
                        LocalDate.of(2026, 8, 29), true, true, AuthProvider.GOOGLE,
                        "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=200")
        );
    }

    public List<DemoAddress> addressPool() {
        return List.of(
                new DemoAddress("128 Nguyễn Trãi", "Phường Bến Thành", "Quận 1", "TP. Hồ Chí Minh"),
                new DemoAddress("45 Lê Lợi", "Phường Bến Nghé", "Quận 1", "TP. Hồ Chí Minh"),
                new DemoAddress("77 Cách Mạng Tháng 8", "Phường 6", "Quận 3", "TP. Hồ Chí Minh"),
                new DemoAddress("12 Phan Xích Long", "Phường 2", "Phú Nhuận", "TP. Hồ Chí Minh"),
                new DemoAddress("236 Hoàng Diệu", "Phường 4", "Quận 4", "TP. Hồ Chí Minh"),
                new DemoAddress("9 Lý Thường Kiệt", "Phường Trần Hưng Đạo", "Hoàn Kiếm", "Hà Nội"),
                new DemoAddress("158 Thái Hà", "Phường Trung Liệt", "Đống Đa", "Hà Nội"),
                new DemoAddress("30 Nguyễn Văn Cừ", "Phường Bồ Đề", "Long Biên", "Hà Nội"),
                new DemoAddress("401 Nguyễn Tất Thành", "Phường Hòa Cường Bắc", "Hải Châu", "Đà Nẵng"),
                new DemoAddress("88 Trần Phú", "Phường Thạch Thang", "Hải Châu", "Đà Nẵng"),
                new DemoAddress("25 Trần Hưng Đạo", "Phường Lộc Thọ", "Nha Trang", "Khánh Hòa"),
                new DemoAddress("6 Hùng Vương", "Phường 1", "Đà Lạt", "Lâm Đồng"),
                new DemoAddress("202 Nguyễn Trung Trực", "Phường Vĩnh Bảo", "Rạch Giá", "Kiên Giang"),
                new DemoAddress("15 Điện Biên Phủ", "Phường Ninh Kiều", "Ninh Kiều", "Cần Thơ"),
                new DemoAddress("72 Phạm Văn Đồng", "Phường Hiệp Bình Chánh", "TP. Thủ Đức", "TP. Hồ Chí Minh")
        );
    }

    public List<String> cancellationReasons() {
        return List.of(
                "Khách hàng đổi ý, không muốn mua nữa",
                "Khách hàng đặt nhầm số lượng và muốn đặt lại đơn mới",
                "Không liên hệ được với khách hàng sau 3 lần gọi",
                "Khách hàng báo đã tìm được sản phẩm tương tự với giá tốt hơn",
                "Sản phẩm tạm hết hàng tại kho khu vực, không kịp giao trong ngày",
                "Khách hàng yêu cầu hủy do thay đổi địa chỉ nhận hàng"
        );
    }

    public List<String> reviewComments(int rating) {
        return switch (rating) {
            case 5 -> List.of(
                    "Sản phẩm đóng gói bằng hộp carton tái chế, không có bọc ni-lông, đúng tinh thần sống xanh. Chất lượng vượt mong đợi, mình sẽ mua lại.",
                    "Giao hàng nhanh, sản phẩm cầm chắc tay và đúng mô tả. Rất đáng tiền, đóng gói thân thiện môi trường.",
                    "Dùng được 2 tuần vẫn rất ổn định. Thích nhất là thông tin vật liệu và chứng nhận xanh ghi rõ ràng trên sản phẩm.",
                    "Mua làm quà tặng cho đồng nghiệp, ai cũng khen. Sẽ ủng hộ EcoMart tiếp vì đóng gói xanh và hàng chính hãng.",
                    "Chất lượng tốt hơn cả kỳ vọng, giá hợp lý cho một sản phẩm bền vững. Hy vọng shop bổ sung thêm nhiều mẫu mã."
            );
            case 4 -> List.of(
                    "Sản phẩm đẹp và đúng mô tả, chỉ tiếc thời gian giao hơi lâu so với dự kiến một chút. Vẫn rất đáng mua.",
                    "Chất lượng ổn trong tầm giá, đóng gói kỹ. Nếu shop bổ sung thêm mã màu thì mình sẽ chấm 5 sao.",
                    "Dùng tốt, đúng tiêu chí bền vững. Mong shop cải thiện khâu đóng gói để hạn chế móp hộp khi vận chuyển.",
                    "Hàng nhận đủ, đúng phân loại. Chất liệu tự nhiên dùng khá thích tay, mình hài lòng.",
                    "Giá tốt so với chất lượng, sản phẩm sạch mùi và an toàn cho trẻ nhỏ trong nhà."
            );
            case 3 -> List.of(
                    "Sản phẩm tạm ổn, đúng mô tả nhưng kích thước hơi nhỏ so với mình hình dung. Mọi thứ khác đều ổn.",
                    "Chất lượng ở mức trung bình khá, dùng được nhưng chưa thật sự nổi bật so với giá.",
                    "Giao hàng đúng hẹn, sản phẩm ổn định. Mình chờ thêm thời gian sử dụng để đánh giá kỹ hơn.",
                    "Hàng đúng mẫu nhưng hộp bị móp nhẹ ở góc. Bên trong vẫn nguyên vẹn nên mình chấp nhận.",
                    "Tạm ổn trong tầm giá, tuy nhiên hướng dẫn sử dụng nên in rõ ràng hơn."
            );
            case 2 -> List.of(
                    "Sản phẩm nhận được có vết xước nhỏ ở phần vỏ. Shop đã hỗ trợ đổi trả nhưng mình hơi thất vọng về khâu kiểm hàng.",
                    "Chất liệu không giống kỳ vọng trong ảnh, mùi tự nhiên hơi nồng khi mới mở hộp. Mình phải phơi vài ngày mới dùng được.",
                    "Giao hàng chậm gần 4 ngày so với cam kết, sản phẩm thì tạm được. Mong shop cải thiện khâu vận chuyển."
            );
            default -> List.of(
                    "Sản phẩm bị lỗi ngay khi mở hộp, ren bị hở nên không dùng được. Mình đã gửi yêu cầu đổi trả kèm hình ảnh.",
                    "Nhận hàng sai phân loại và thiếu 1 món so với đơn đặt. Rất mong shop kiểm tra lại khâu soạn hàng."
            );
        };
    }

    public List<String> returnReasons() {
        return List.of(
                "Sản phẩm bị lỗi kỹ thuật ngay khi nhận hàng",
                "Sản phẩm giao không đúng màu/phân loại đã đặt",
                "Sản phẩm bị móp méo, nứt trong quá trình vận chuyển",
                "Chất lượng sản phẩm không đúng như mô tả trên website",
                "Thiếu phụ kiện đi kèm theo bộ sản phẩm",
                "Kích thước không phù hợp với nhu cầu sử dụng"
        );
    }

    public List<String> evidenceUrls() {
        return List.of(
                "https://images.unsplash.com/photo-1584856936202-1d479a90d7c5?auto=format&fit=crop&q=80&w=600",
                "https://images.unsplash.com/photo-1595246140625-573b715d11dc?auto=format&fit=crop&q=80&w=600",
                "https://images.unsplash.com/photo-1607083206968-13611e3d76db?auto=format&fit=crop&q=80&w=600",
                "https://images.unsplash.com/photo-1607081724556-8f4b1d3e0b23?auto=format&fit=crop&q=80&w=600",
                "https://images.unsplash.com/photo-1615486364121-9f4f4b1ea6a6?auto=format&fit=crop&q=80&w=600",
                "https://images.unsplash.com/photo-1592078615290-033ee584e267?auto=format&fit=crop&q=80&w=600"
        );
    }

    public record DemoContact(
            String fullName,
            String email,
            String phone,
            String subject,
            String content,
            boolean resolved,
            int daysAgo
    ) {
    }

    public List<DemoContact> contactMessages() {
        return List.of(
                new DemoContact("Nguyễn Văn An", "an.nguyen@gmail.com", "0903123456",
                        "Hỏi về chính sách đại lý phân phối sản phẩm xanh",
                        "Chào EcoMart, tôi đang vận hành chuỗi cửa hàng tiện lợi tại Quận 1. Tôi muốn tìm hiểu bảng giá sỉ cho bình giữ nhiệt vỏ tre và ống hút cỏ bàng để phân phối lại. Nhờ bộ phận kinh doanh liên hệ giúp tôi.",
                        false, 0),
                new DemoContact("Trần Thị Mai", "mai.tran@gmail.com", "0912765432",
                        "Tư vấn quà tặng doanh nghiệp thân thiện môi trường",
                        "Công ty tôi muốn đặt 200 set quà tặng gồm bình giữ nhiệt in logo và túi vải canvas cho sự kiện tổng kết cuối năm. Nhờ EcoMart gửi báo giá chi tiết kèm thời gian sản xuất dự kiến.",
                        false, 1),
                new DemoContact("Phạm Thu Hà", "ha.pham@gmail.com", "0934556677",
                        "Yêu cầu xuất hóa đơn VAT cho đơn hàng doanh nghiệp",
                        "Tôi đã nhận hàng đúng hẹn. Nhờ ban quản trị xuất hóa đơn điện tử theo thông tin công ty mà tôi đã ghi chú trong đơn hàng. Cảm ơn EcoMart!",
                        true, 4),
                new DemoContact("Lê Hoàng Nam", "nam.le@yahoo.com", "0988112233",
                        "Góp ý về vật liệu đóng gói thùng carton",
                        "Rất hài lòng với xà phòng than tre. Điểm cộng là EcoMart đóng gói hoàn toàn bằng carton tái chế, không dùng bọc ni-lông bóng khí. Mong shop giữ vững tiêu chuẩn này.",
                        true, 5),
                new DemoContact("Võ Minh Tuấn", "tuan.vo@gmail.com", "0909224466",
                        "Hỏi thời gian bảo hành của đèn bàn tre",
                        "Tôi đang quan tâm sản phẩm đèn bàn tre sạc USB. Cho tôi hỏi thời gian bảo hành chính hãng là bao lâu và có hỗ trợ đổi mới nếu lỗi từ nhà sản xuất không?",
                        false, 2),
                new DemoContact("Đặng Thùy Linh", "linh.dang@gmail.com", "0977335511",
                        "Phản hồi về đơn hàng giao chậm",
                        "Đơn hàng của tôi bị chậm 3 ngày so với dự kiến. Nhân viên CSKH đã chủ động gọi xin lỗi và bù voucher, tôi đánh giá cao cách xử lý nên vẫn tiếp tục ủng hộ shop.",
                        true, 7),
                new DemoContact("Bùi Quốc Bảo", "bao.bui@outlook.com", "0945667788",
                        "Đề xuất bổ sung bao bì hộp cơm bã mía kích thước lớn",
                        "Bên mình kinh doanh quán ăn healthy, muốn đặt hộp cơm bã mía loại 1000ml. Nhờ shop nghiên cứu bổ sung dòng kích thước lớn để mình chuyển sang dùng hoàn toàn vật liệu phân hủy sinh học.",
                        false, 1),
                new DemoContact("Hoàng Ngọc Lan", "lan.hoang@gmail.com", "0968123999",
                        "Cảm ơn đội ngũ CSKH EcoMart",
                        "Mình đặt nhầm phân loại sản phẩm, chỉ nhắn tin qua trang liên hệ và được hỗ trợ đổi sang đúng loại trong 2 ngày. Đánh giá 5 sao cho dịch vụ khách hàng của EcoMart.",
                        true, 10)
        );
    }

    // ────────────────────────────────────────────────────────────
    //  Hằng số & tiện ích dùng chung giữa các Demo seeder
    // ────────────────────────────────────────────────────────────

    public static final String DEMO_CUSTOMER_PASSWORD = "Customer123!";
    public static final String MAIN_CUSTOMER_EMAIL = "customer@ecomart.com";
    public static final String RISK_CUSTOMER_EMAIL = "quan.tran@outlook.com";
    public static final String COSMETIC_CATEGORY_NAME = "Mỹ Phẩm Thuần Chay";
    public static final String PREMIUM_WARRANTY_PRODUCT_NAME = "Đèn Bàn Tre Sạc USB Ánh Sáng Ấm Bamboo Light";
    public static final String OUT_OF_STOCK_PRODUCT_NAME = "Nến Thơm Sáp Đậu Nành Tinh Dầu Bạc Hà 180g";

    public static final int DEFAULT_RETURN_DAYS = 7;
    public static final int COSMETIC_RETURN_DAYS = 3;
    public static final int DEFAULT_WARRANTY_DAYS = 180;
    public static final int PREMIUM_WARRANTY_DAYS = 365;

    public static final String SENDER_NAME = "Kho Tổng EcoMart";
    public static final String SENDER_PHONE = "0281234567";
    public static final String SENDER_ADDRESS = "12 Đường A, Phường B, Quận C, TP. Hồ Chí Minh";
    public static final LocalDate MAIN_CUSTOMER_JOINED = LocalDate.of(2026, 2, 10);

    public static final List<String> HUB_LOCATIONS = List.of(
            "Kho Tổng EcoMart, TP. Hồ Chí Minh",
            "Trung tâm luân chuyển Eco Express, TP. Hồ Chí Minh",
            "Bưu cục phát Hà Nội",
            "Bưu cục phát Đà Nẵng",
            "Bưu cục phát Cần Thơ"
    );

    public static final List<ShippingCarrier> CARRIERS = List.of(
            ShippingCarrier.ECO_EXPRESS, ShippingCarrier.GHN, ShippingCarrier.GHTK, ShippingCarrier.VIETTEL_POST);

    private final AtomicInteger orderSequence = new AtomicInteger();
    private final AtomicInteger paymentSequence = new AtomicInteger();
    private final AtomicInteger shippingSequence = new AtomicInteger();
    private final AtomicInteger returnSequence = new AtomicInteger();

    public String nextOrderCode(LocalDateTime orderedAt) {
        return "EM-" + orderedAt.toLocalDate().format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                + "-" + String.format("%05d", orderSequence.incrementAndGet());
    }

    public String nextPaymentRef(String orderCode, String suffix) {
        return orderCode + "-P" + suffix + String.format("%08d", paymentSequence.incrementAndGet());
    }

    public String nextGatewayTransactionNo(PaymentGateway gateway) {
        return (gateway == PaymentGateway.VNPAY ? "VNP" : "SP") + (14000000L + paymentSequence.get());
    }

    public ShippingCarrier nextCarrier() {
        return CARRIERS.get(shippingSequence.get() % CARRIERS.size());
    }

    public BigDecimal nextShippingFee() {
        return BigDecimal.valueOf(25000L + (shippingSequence.get() % 4) * 5000L);
    }

    public String nextTrackingNumber(ShippingCarrier carrier, LocalDate date) {
        return "ECO-" + carrier.name().substring(0, 3) + "-"
                + date.format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                + "-" + String.format("%05d", shippingSequence.incrementAndGet());
    }

    public String nextReturnCode(LocalDate date) {
        return "RET-" + date.format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                + "-" + String.format("%04d", returnSequence.incrementAndGet());
    }

    public String formatAddress(Address address) {
        if (address == null) {
            return "Khách hàng nhận tại cửa hàng EcoMart, TP. Hồ Chí Minh";
        }
        return address.getAddressDetail() + ", " + address.getWard() + ", "
                + address.getDistrict() + ", " + address.getProvince();
    }

    /** Policy 3 tầng: mỹ phẩm có hạn đổi trả riêng 3 ngày (policy cấp danh mục). */
    public int returnDaysFor(Product product) {
        if (product.getCategory() != null && COSMETIC_CATEGORY_NAME.equals(product.getCategory().getName())) {
            return COSMETIC_RETURN_DAYS;
        }
        return DEFAULT_RETURN_DAYS;
    }

    /** Đèn bàn tre có policy bảo hành 365 ngày ở cấp sản phẩm. */
    public int warrantyDaysFor(Product product) {
        return PREMIUM_WARRANTY_PRODUCT_NAME.equals(product.getName())
                ? PREMIUM_WARRANTY_DAYS
                : DEFAULT_WARRANTY_DAYS;
    }
}
