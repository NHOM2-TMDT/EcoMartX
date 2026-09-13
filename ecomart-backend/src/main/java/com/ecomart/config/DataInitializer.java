package com.ecomart.config;

import com.ecomart.entity.ContentPage;
import com.ecomart.entity.Role;
import com.ecomart.entity.StoreSetting;
import com.ecomart.repository.ContentPageRepository;
import com.ecomart.repository.RoleRepository;
import com.ecomart.repository.StoreSettingRepository;
import com.ecomart.service.ContentPageService;
import com.ecomart.service.StoreSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Dữ liệu nền (không phải dữ liệu demo): role hệ thống, trang nội dung, cấu hình cửa hàng và
 * policy toàn sàn. Luôn chạy, idempotent, và chạy TRƯỚC {@link DataSeeder} / {@link DemoDataSeeder}.
 */
@Component
@Order(2)
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final ContentPageRepository contentPageRepository;
    private final StoreSettingRepository storeSettingRepository;
    private final com.ecomart.repository.PolicyRepository policyRepository;

    @Override
    public void run(String... args) {
        initRoles();
        initContentPages();
        initStoreSettings();
        initPolicies();
    }

    private void initPolicies() {
        if (policyRepository.findFirstByProductIdIsNullAndCategoryIdIsNullAndPolicyTypeAndIsActiveTrue(com.ecomart.entity.enums.PolicyType.RETURN).isEmpty()) {
            policyRepository.save(com.ecomart.entity.Policy.builder()
                    .name("Chính sách Đổi trả Toàn sàn")
                    .policyType(com.ecomart.entity.enums.PolicyType.RETURN)
                    .durationDays(7)
                    .shippingFeeBearer(com.ecomart.entity.enums.FeeBearer.SHOP)
                    .conditionsDescription("Hỗ trợ đổi trả miễn phí trong 7 ngày kể từ khi nhận hàng đối với sản phẩm bị lỗi kỹ thuật hoặc giao sai. "
                            + "Sản phẩm cần còn nguyên tem mác, hộp đựng và chưa qua sử dụng. EcoMart chịu toàn bộ phí vận chuyển hai chiều.")
                    .isActive(true)
                    .build());
        }
        if (policyRepository.findFirstByProductIdIsNullAndCategoryIdIsNullAndPolicyTypeAndIsActiveTrue(com.ecomart.entity.enums.PolicyType.WARRANTY).isEmpty()) {
            policyRepository.save(com.ecomart.entity.Policy.builder()
                    .name("Chính sách Bảo hành Toàn sàn")
                    .policyType(com.ecomart.entity.enums.PolicyType.WARRANTY)
                    .durationDays(180)
                    .shippingFeeBearer(com.ecomart.entity.enums.FeeBearer.SHOP)
                    .conditionsDescription("Bảo hành chính hãng 6 tháng cho các lỗi kỹ thuật phát sinh từ nhà sản xuất. "
                            + "Không áp dụng cho hư hỏng do va đập, ngấm nước hoặc sử dụng sai hướng dẫn.")
                    .isActive(true)
                    .build());
        }
    }

    private void initRoles() {
        if (!roleRepository.existsByName(com.ecomart.entity.enums.RoleName.ADMIN.name())) {
            roleRepository.save(Role.builder().name(com.ecomart.entity.enums.RoleName.ADMIN.name()).description("Quản trị viên hệ thống").build());
        }
        if (!roleRepository.existsByName(com.ecomart.entity.enums.RoleName.MANAGER.name())) {
            roleRepository.save(Role.builder().name(com.ecomart.entity.enums.RoleName.MANAGER.name()).description("Quản lý vận hành và kinh doanh").build());
        }
        if (!roleRepository.existsByName(com.ecomart.entity.enums.RoleName.CUSTOMER.name())) {
            roleRepository.save(Role.builder().name(com.ecomart.entity.enums.RoleName.CUSTOMER.name()).description("Khách hàng mua sắm").build());
        }
    }

    private void initContentPages() {
        if (!contentPageRepository.existsBySlug(ContentPageService.RETURN_POLICY)) {
            contentPageRepository.save(ContentPage.builder()
                    .slug(ContentPageService.RETURN_POLICY)
                    .title("Chính sách đổi trả")
                    .content("""
                            EcoMart hỗ trợ đổi trả trong vòng 7 ngày kể từ thời điểm bạn nhận hàng, áp dụng cho sản phẩm bị lỗi sản xuất hoặc không đúng mô tả.

                            ĐIỀU KIỆN ĐƯỢC ĐỔI TRẢ
                            - Sản phẩm còn nguyên tem, mác, hộp đựng và phụ kiện đi kèm.
                            - Chưa qua sử dụng, không có dấu hiệu giặt tẩy hoặc va đập.
                            - Có ảnh/video mô tả tình trạng lỗi để đối chiếu nhanh hơn.

                            QUY TRÌNH 3 BƯỚC
                            1. Vào mục Đơn hàng của tôi, chọn đơn đã hoàn thành và gửi yêu cầu đổi trả kèm hình ảnh.
                            2. EcoMart duyệt yêu cầu và điều bưu tá tới lấy hàng tại địa chỉ bạn đăng ký.
                            3. Sau khi kiểm định QC đạt, đơn được hoàn tiền (tối đa 3 ngày làm việc) hoặc gửi sản phẩm đổi mới.

                            CHI PHÍ VẬN CHUYỂN
                            Đối với lỗi từ nhà sản xuất hoặc giao sai, EcoMart chịu 100% phí vận chuyển hai chiều.
                            """)
                    .build());
        }
        if (!contentPageRepository.existsBySlug(ContentPageService.WARRANTY_POLICY)) {
            contentPageRepository.save(ContentPage.builder()
                    .slug(ContentPageService.WARRANTY_POLICY)
                    .title("Chính sách bảo hành")
                    .content("""
                            Các sản phẩm gia dụng và bình giữ nhiệt tại EcoMart được bảo hành chính hãng từ 6 đến 12 tháng tùy theo từng loại sản phẩm.

                            THỜI HẠN BẢO HÀNH
                            - Gia dụng tiêu chuẩn: 180 ngày.
                            - Sản phẩm cao cấp (đèn bàn tre sạc USB...): 365 ngày.
                            - Mỹ phẩm và thực phẩm hữu cơ: không áp dụng bảo hành, chỉ áp dụng đổi trả trong 3 ngày với mỹ phẩm và theo hạn dùng với thực phẩm.

                            TRƯỜNG HỢP ĐƯỢC BẢO HÀNH
                            - Lỗi kỹ thuật phát sinh từ nhà sản xuất, lỗi bo mạch, lỗi chốt van, lỗi ren nắp.
                            - Sản phẩm hư hỏng ngay khi mở hộp do khâu vận chuyển, có thông báo trong 48 giờ.

                            TRƯỜNG HỢP KHÔNG ĐƯỢC BẢO HÀNH
                            - Sản phẩm đã bị tháo rời, va đập mạnh, ngấm nước hoặc sử dụng sai hướng dẫn.
                            - Sản phẩm quá thời hạn bảo hành hoặc không còn hoá đơn, mã đơn hàng.
                            """)
                    .build());
        }
        if (!contentPageRepository.existsBySlug(ContentPageService.SHIPPING_POLICY)) {
            contentPageRepository.save(ContentPage.builder()
                    .slug(ContentPageService.SHIPPING_POLICY)
                    .title("Chính sách vận chuyển")
                    .content("""
                            EcoMart giao hàng toàn quốc với phương thức đóng gói xanh: hộp carton tái chế, băng keo sinh học tự phân hủy và không dùng bọc nilon bóng khí.

                            THỜI GIAN GIAO HÀNG
                            - Nội thành TP. Hồ Chí Minh và Hà Nội: 1 - 2 ngày làm việc.
                            - Các tỉnh thành khác: 2 - 4 ngày làm việc.
                            - Đơn hàng được xử lý trước 16h sẽ được đóng gói và bàn giao ngay trong ngày.

                            PHƯƠNG THỨC THANH TOÁN
                            - COD: thanh toán tiền mặt khi nhận hàng.
                            - VNPay Sandbox: thanh toán trực tuyến qua cổng VNPay.
                            - SePay VietQR: quét mã QR Napas 24/7, xác nhận tự động.

                            THEO DÕI ĐƠN HÀNG
                            Mỗi vận đơn có mã theo dõi riêng, cập nhật hành trình theo từng bước: sẵn sàng lấy hàng, đã lấy hàng, tới bưu cục phát, đang giao và đã giao thành công.
                            """)
                    .build());
        }
    }

    private void initStoreSettings() {
        initSingleSetting(StoreSettingService.KEY_STORE_PHONE, "0281234567");
        initSingleSetting(StoreSettingService.KEY_STORE_EMAIL, "contact@ecomart.vn");
        initSingleSetting(StoreSettingService.KEY_STORE_ADDRESS, "12 Đường A, Phường B, Quận C, TP. Hồ Chí Minh");
        initSingleSetting(StoreSettingService.KEY_MAP_EMBED_URL, "https://www.google.com/maps/embed?pb=!1m18!1m12!1m3!1d3919.424167520037!2d106.6983483!3d10.7787834!2m3!1f0!2f0!3f0!3m2!1i1024!2i768!4f13.1!3m3!1m2!1s0x0%3A0x0!2zMTDCsDQ2JzQzLjYiTiAxMDbCsDQxJzU0LjEiRQ!5e0!3m2!1svi!2s!4v1620000000000!5m2!1svi!2s");
    }

    private void initSingleSetting(String key, String defaultValue) {
        if (!storeSettingRepository.existsById(key)) {
            storeSettingRepository.save(StoreSetting.builder()
                    .settingKey(key)
                    .settingValue(defaultValue)
                    .build());
        }
    }
}
