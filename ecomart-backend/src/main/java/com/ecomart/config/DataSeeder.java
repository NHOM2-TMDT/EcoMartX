package com.ecomart.config;

import com.ecomart.entity.*;
import com.ecomart.entity.enums.*;
import com.ecomart.repository.*;
import com.ecomart.service.ContentPageService;
import com.ecomart.service.StoreSettingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/**
 * DataSeeder Master Orchestrator cho EcoMartX.
 * Chuyên ngành: Đồ dùng & Bao bì ăn uống thân thiện môi trường (B2C & B2B).
 * Khởi tạo dữ liệu mẫu hoàn chỉnh, chuẩn thương mại, 100% idempotent.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

        private final RoleRepository roleRepository;
        private final UserRepository userRepository;
        private final AddressRepository addressRepository;
        private final PasswordEncoder passwordEncoder;
        private final StoreSettingRepository storeSettingRepository;
        private final ContentPageRepository contentPageRepository;
        private final BrandRepository brandRepository;
        private final CertificationRepository certificationRepository;
        private final CategoryRepository categoryRepository;
        private final ProductRepository productRepository;
        private final ProductImageRepository productImageRepository;
        private final InventoryRepository inventoryRepository;
        private final PolicyRepository policyRepository;
        private final OrderRepository orderRepository;
        private final OrderItemRepository orderItemRepository;
        private final PaymentTransactionRepository paymentTransactionRepository;
        private final ShippingOrderRepository shippingOrderRepository;
        private final ShippingLogRepository shippingLogRepository;
        private final ReviewRepository reviewRepository;
        private final ReturnRequestRepository returnRequestRepository;
        private final ReturnRequestItemRepository returnRequestItemRepository;
        private final ReturnRequestEvidenceRepository returnRequestEvidenceRepository;
        private final ContactMessageRepository contactMessageRepository;

        @Override
        @Transactional
        public void run(String... args) {
                log.info("================================================================================");
                log.info("BẮT ĐẦU QUY TRÌNH DATA SEEDER TỔNG THỂ CHO ECOMARTX (ECO TABLEWARE & PACKAGING)");
                log.info("================================================================================");

                // 1. Roles
                Map<String, Role> roles = seedRoles();

                // 2. Users & Addresses
                Map<String, User> users = seedUsers(roles);
                seedAddresses(users);

                // 3. Store Settings & Content Pages
                seedStoreSettings();
                seedContentPages();

                // 4. Brands & Certifications
                Map<String, Brand> brands = seedBrands();
                Map<String, Certification> certifications = seedCertifications();

                // 5. Categories
                Map<String, Category> categories = seedCategories();

                // 6. Products & Inventories (24 SKUs)
                Map<String, Product> products = seedProducts(categories, brands, certifications);

                // 7. Policies
                seedPolicies(categories, products);

                // 8. Orders & OrderItems
                Map<String, Order> orders = seedOrders(users, products);

                // 9. Shipping Orders & Logs
                seedShippingOrders(orders);

                // 10. Reviews
                seedReviews(users, orders, products);

                // 11. Return Requests & Evidences
                seedReturnRequests(users, orders);

                // 12. Contact Messages (B2B & B2C)
                seedContactMessages();

                log.info("================================================================================");
                log.info("KHỞI TẠO DỮ LIỆU SEEDER CHO ECOMARTX THÀNH CÔNG VÀ SẴN SÀNG VẬN HÀNH!");
                log.info("================================================================================");
        }

        // =================================================================================
        // 1. ROLES
        // =================================================================================
        private Map<String, Role> seedRoles() {
                Map<String, Role> map = new HashMap<>();
                for (RoleName roleName : RoleName.values()) {
                        Role role = roleRepository.findByName(roleName.name())
                                        .orElseGet(() -> roleRepository.save(Role.builder()
                                                        .name(roleName.name())
                                                        .description("Vai trò " + roleName.name()
                                                                        + " trong hệ thống EcoMartX")
                                                        .build()));
                        map.put(roleName.name(), role);
                }
                log.info("1. Khởi tạo Roles hoàn tất.");
                return map;
        }

        // =================================================================================
        // 2. USERS & ADDRESSES
        // =================================================================================
        private Map<String, User> seedUsers(Map<String, Role> roles) {
                Map<String, User> userMap = new HashMap<>();

                // Admin
                User admin = userRepository.findByEmail("admin@ecomart.com")
                                .orElseGet(() -> userRepository.save(User.builder()
                                                .fullName("Admin EcoMartX")
                                                .email("admin@ecomart.com")
                                                .passwordHash(passwordEncoder.encode("Admin123!"))
                                                .phoneNumber("0900000000")
                                                .isActive(true)
                                                .isEmailVerified(true)
                                                .role(roles.get(RoleName.ADMIN.name()))
                                                .build()));
                userMap.put("admin", admin);

                // Manager
                User manager = userRepository.findByEmail("manager@ecomart.com")
                                .orElseGet(() -> userRepository.save(User.builder()
                                                .fullName("Manager EcoMartX")
                                                .email("manager@ecomart.com")
                                                .passwordHash(passwordEncoder.encode("Manager123!"))
                                                .phoneNumber("0911111111")
                                                .isActive(true)
                                                .isEmailVerified(true)
                                                .role(roles.get(RoleName.MANAGER.name()))
                                                .build()));
                userMap.put("manager", manager);

                // Customer B2C (Nguyễn Văn Hùng)
                User customer = userRepository.findByEmail("customer@ecomart.com")
                                .orElseGet(() -> userRepository.save(User.builder()
                                                .fullName("Nguyễn Văn Hùng")
                                                .email("customer@ecomart.com")
                                                .passwordHash(passwordEncoder.encode("Customer123!"))
                                                .phoneNumber("0922222222")
                                                .isActive(true)
                                                .isEmailVerified(true)
                                                .role(roles.get(RoleName.CUSTOMER.name()))
                                                .build()));
                userMap.put("customer", customer);

                // Customer B2B (Chuỗi Bếp Xanh Takeaway)
                User b2bPartner = userRepository.findByEmail("b2b.foodbox@gmail.com")
                                .orElseGet(() -> userRepository.save(User.builder()
                                                .fullName("Chuỗi Bếp Xanh Cơm Trưa Takeaway")
                                                .email("b2b.foodbox@gmail.com")
                                                .passwordHash(passwordEncoder.encode("Customer123!"))
                                                .phoneNumber("0933333333")
                                                .isActive(true)
                                                .isEmailVerified(true)
                                                .role(roles.get(RoleName.CUSTOMER.name()))
                                                .build()));
                userMap.put("b2bPartner", b2bPartner);

                // Customer B2C (Phạm Thu Hà - Gia đình picnic)
                User thuHa = userRepository.findByEmail("thuha.picnic@gmail.com")
                                .orElseGet(() -> userRepository.save(User.builder()
                                                .fullName("Phạm Thu Hà")
                                                .email("thuha.picnic@gmail.com")
                                                .passwordHash(passwordEncoder.encode("Customer123!"))
                                                .phoneNumber("0944444444")
                                                .isActive(true)
                                                .isEmailVerified(true)
                                                .role(roles.get(RoleName.CUSTOMER.name()))
                                                .build()));
                userMap.put("thuHa", thuHa);

                // Blocked Customer (Tài khoản bị khóa để kiểm tra trang quản trị Admin)
                User blockedUser = userRepository.findByEmail("tran.bao.fraud@gmail.com")
                                .orElseGet(() -> userRepository.save(User.builder()
                                                .fullName("Trần Quốc Bảo (Locked)")
                                                .email("tran.bao.fraud@gmail.com")
                                                .passwordHash(passwordEncoder.encode("Customer123!"))
                                                .phoneNumber("0955555555")
                                                .isActive(false)
                                                .isEmailVerified(true)
                                                .role(roles.get(RoleName.CUSTOMER.name()))
                                                .build()));
                userMap.put("blockedUser", blockedUser);

                log.info("2. Khởi tạo Users hoàn tất (Admin, Manager, Customer B2C, B2B Partner, Locked User).");
                return userMap;
        }

        private void seedAddresses(Map<String, User> users) {
                User customer = users.get("customer");
                if (customer != null && addressRepository
                                .findByUserIdOrderByIsDefaultDescCreatedAtDesc(customer.getId()).isEmpty()) {
                        addressRepository.save(Address.builder()
                                        .user(customer)
                                        .recipientName("Nguyễn Văn Hùng")
                                        .recipientPhone("0922222222")
                                        .addressDetail("128 Nguyễn Đình Chiểu")
                                        .ward("Phường Võ Thị Sáu")
                                        .district("Quận 3")
                                        .province("TP. Hồ Chí Minh")
                                        .isDefault(true)
                                        .build());

                        addressRepository.save(Address.builder()
                                        .user(customer)
                                        .recipientName("Nguyễn Văn Hùng (Văn Phòng)")
                                        .recipientPhone("0922222222")
                                        .addressDetail("45 Hoàng Diệu")
                                        .ward("Phường 5")
                                        .district("Quận Phú Nhuận")
                                        .province("TP. Hồ Chí Minh")
                                        .isDefault(false)
                                        .build());
                }

                User b2b = users.get("b2bPartner");
                if (b2b != null && addressRepository.findByUserIdOrderByIsDefaultDescCreatedAtDesc(b2b.getId())
                                .isEmpty()) {
                        addressRepository.save(Address.builder()
                                        .user(b2b)
                                        .recipientName("Bếp Xanh Takeaway - Kho Tổng")
                                        .recipientPhone("0933333333")
                                        .addressDetail("88 Pasteur")
                                        .ward("Phường Bến Nghé")
                                        .district("Quận 1")
                                        .province("TP. Hồ Chí Minh")
                                        .isDefault(true)
                                        .build());
                }

                User thuHa = users.get("thuHa");
                if (thuHa != null && addressRepository.findByUserIdOrderByIsDefaultDescCreatedAtDesc(thuHa.getId())
                                .isEmpty()) {
                        addressRepository.save(Address.builder()
                                        .user(thuHa)
                                        .recipientName("Phạm Thu Hà")
                                        .recipientPhone("0944444444")
                                        .addressDetail("215 Cầu Giấy")
                                        .ward("Phường Dịch Vọng")
                                        .district("Quận Cầu Giấy")
                                        .province("Hà Nội")
                                        .isDefault(true)
                                        .build());
                }
                log.info("2.1. Khởi tạo Sổ địa chỉ mẫu cho khách hàng hoàn tất.");
        }

        // =================================================================================
        // 3. STORE SETTINGS & CONTENT PAGES
        // =================================================================================
        private void seedStoreSettings() {
                initSingleSetting(StoreSettingService.KEY_STORE_PHONE, "0281234567");
                initSingleSetting(StoreSettingService.KEY_STORE_EMAIL, "contact@ecomart.vn");
                initSingleSetting(StoreSettingService.KEY_STORE_ADDRESS,
                                "12 Đường A, Phường B, Quận C, TP. Hồ Chí Minh");
                initSingleSetting(StoreSettingService.KEY_MAP_EMBED_URL,
                                "https://www.google.com/maps/embed?pb=!1m18!1m12!1m3!1d3919.424167520037!2d106.6983483!3d10.7787834!2m3!1f0!2f0!3f0!3m2!1i1024!2i768!4f13.1!3m3!1m2!1s0x0%3A0x0!2zMTDCsDQ2JzQzLjYiTiAxMDbCsDQxJzU0LjEiRQ!5e0!3m2!1svi!2s!4v1620000000000!5m2!1svi!2s");
                log.info("3.1. Khởi tạo Cấu hình cửa hàng (StoreSettings) hoàn tất.");
        }

        private void initSingleSetting(String key, String defaultValue) {
                if (!storeSettingRepository.existsById(key)) {
                        storeSettingRepository.save(StoreSetting.builder()
                                        .settingKey(key)
                                        .settingValue(defaultValue)
                                        .build());
                }
        }

        private void seedContentPages() {
                if (!contentPageRepository.existsBySlug(ContentPageService.RETURN_POLICY)) {
                        contentPageRepository.save(ContentPage.builder()
                                        .slug(ContentPageService.RETURN_POLICY)
                                        .title("Chính sách đổi trả")
                                        .content("EcoMartX hỗ trợ đổi trả sản phẩm bao bì ăn uống trong vòng 7 ngày kể từ khi nhận hàng đối với sản phẩm bị dập vỡ, biến dạng trong quá trình vận chuyển hoặc lỗi sản xuất.")
                                        .build());
                }
                if (!contentPageRepository.existsBySlug(ContentPageService.WARRANTY_POLICY)) {
                        contentPageRepository.save(ContentPage.builder()
                                        .slug(ContentPageService.WARRANTY_POLICY)
                                        .title("Chính sách kiểm định & chất lượng")
                                        .content("Toàn bộ sản phẩm bao bì bã mía, giấy kraft và gỗ/tre tại EcoMartX đạt tiêu chuẩn an toàn tiếp xúc thực phẩm FDA, BPI Compostable và FSC, không thôi nhiễm chất độc hại khi dùng cho đồ ăn nóng.")
                                        .build());
                }
                if (!contentPageRepository.existsBySlug(ContentPageService.SHIPPING_POLICY)) {
                        contentPageRepository.save(ContentPage.builder()
                                        .slug(ContentPageService.SHIPPING_POLICY)
                                        .title("Chính sách vận chuyển xanh")
                                        .content("EcoMartX hợp tác cùng đơn vị vận chuyển sinh thái Eco Express, đóng gói 100% bằng thùng carton tái chế và băng dính sinh học tự phân hủy.")
                                        .build());
                }
                log.info("3.2. Khởi tạo Trang nội dung chính sách (ContentPages) hoàn tất.");
        }

        // =================================================================================
        // 4. BRANDS & CERTIFICATIONS
        // =================================================================================
        private Map<String, Brand> seedBrands() {
                Map<String, Brand> map = new HashMap<>();
                List<Brand> list = List.of(
                                Brand.builder().name("EcoPack Solutions").description(
                                                "Tiên phong giải pháp bao bì bã mía và tinh bột sinh học tiêu chuẩn xuất khẩu")
                                                .isActive(true).build(),
                                Brand.builder().name("GreenTable Ware").description(
                                                "Đồ dùng ăn uống sinh học 1 lần từ bã mía và sợi tre phân hủy hoàn toàn")
                                                .isActive(true).build(),
                                Brand.builder().name("KraftPaper Eco").description(
                                                "Chuyên sâu các giải pháp ly giấy, tô giấy và bao bì giấy kraft tự nhiên")
                                                .isActive(true).build(),
                                Brand.builder().name("BambooEco Kitchen").description(
                                                "Sản xuất đũa tre, muỗng nĩa gỗ tự nhiên gia công nhẵn mịn tiệt trùng UV")
                                                .isActive(true).build(),
                                Brand.builder().name("BioStraw Vietnam").description(
                                                "Nhà sản xuất ống hút sinh học tự nhiên: cỏ bàng, bã mía, tinh bột gạo")
                                                .isActive(true).build());
                for (Brand b : list) {
                        Brand saved = brandRepository.findByName(b.getName()).orElseGet(() -> brandRepository.save(b));
                        map.put(saved.getName(), saved);
                }
                log.info("4.1. Khởi tạo Brands sinh học hoàn tất (5 thương hiệu).");
                return map;
        }

        private Map<String, Certification> seedCertifications() {
                Map<String, Certification> map = new HashMap<>();
                List<Certification> list = List.of(
                                Certification.builder()
                                                .name("BPI Compostable")
                                                .description("Chứng nhận phân hủy sinh học trong môi trường ủ công nghiệp theo tiêu chuẩn ASTM D6400/D6868")
                                                .iconUrl("https://images.unsplash.com/photo-1542601906990-b4d3fb778b09?w=100")
                                                .isActive(true).build(),
                                Certification.builder()
                                                .name("FDA Food Contact Safe")
                                                .description("Chứng nhận an toàn tiếp xúc trực tiếp thực phẩm theo tiêu chuẩn FDA Hoa Kỳ")
                                                .iconUrl("https://images.unsplash.com/photo-1615485290382-441e4d049cb5?w=100")
                                                .isActive(true).build(),
                                Certification.builder()
                                                .name("FSC Certified")
                                                .description("Chứng nhận nguồn nguyên liệu gỗ và bột giấy từ rừng trồng quản lý bền vững quốc tế")
                                                .iconUrl("https://images.unsplash.com/photo-1532996122724-e3c354a0b15b?w=100")
                                                .isActive(true).build(),
                                Certification.builder()
                                                .name("TÜV Austria OK Compost")
                                                .description("Tiêu chuẩn kiểm nghiệm tự phân hủy sinh học hoàn toàn không sinh hạt vi nhựa")
                                                .iconUrl("https://images.unsplash.com/photo-1544717305-2782549b5136?w=100")
                                                .isActive(true).build(),
                                Certification.builder()
                                                .name("SGS Tested - Heavy Metal Free")
                                                .description("Kiểm nghiệm độc lập SGS chứng minh không thôi nhiễm kim loại nặng và hóa chất độc hại")
                                                .iconUrl("https://images.unsplash.com/photo-1581091226825-a6a2a5aee158?w=100")
                                                .isActive(true).build(),
                                Certification.builder()
                                                .name("ISO 22000 / HACCP")
                                                .description("Tiêu chuẩn quốc tế về hệ thống quản lý an toàn vệ sinh thực phẩm bao bì ăn uống")
                                                .iconUrl("https://images.unsplash.com/photo-1556228720-195a672e8a03?w=100")
                                                .isActive(true).build());
                for (Certification c : list) {
                        Certification saved = certificationRepository.findByName(c.getName())
                                        .orElseGet(() -> certificationRepository.save(c));
                        map.put(saved.getName(), saved);
                }
                log.info("4.2. Khởi tạo Chứng nhận an toàn thực phẩm & xanh hoàn tất (6 chứng chỉ).");
                return map;
        }

        // =================================================================================
        // 5. CATEGORIES
        // =================================================================================
        private Map<String, Category> seedCategories() {
                Map<String, Category> map = new HashMap<>();
                List<Category> list = List.of(
                                Category.builder().name("Hộp Bã Mía & Khay Bã Mía").description(
                                                "Hộp cơm 1-2-3 ngăn, hộp bento, burger và khay thực phẩm từ bã mía tự nhiên chịu nhiệt")
                                                .isActive(true).build(),
                                Category.builder().name("Tô, Bát & Đĩa Sinh Học").description(
                                                "Tô bún phở có nắp chống tràn, đĩa tròn và đĩa vuông phân hủy sinh học phục vụ ăn uống")
                                                .isActive(true).build(),
                                Category.builder().name("Ly, Cốc & Ống Hút Sinh Học").description(
                                                "Ly giấy kraft cách nhiệt, ống hút cỏ bàng sấy khô và ống hút bã mía thân thiện môi trường")
                                                .isActive(true).build(),
                                Category.builder().name("Dao, Muỗng, Nĩa & Đũa Dùng 1 Lần").description(
                                                "Đũa tre bọc giấy tiệt trùng, bộ dao muỗng nĩa gỗ bạch dương tự nhiên không hóa chất")
                                                .isActive(true).build(),
                                Category.builder().name("Bao Bì Mang Về & Phụ Kiện").description(
                                                "Túi giấy kraft takeaway đáy vuông, quai ly bã mía và khăn giấy tre sinh học")
                                                .isActive(true).build(),
                                Category.builder().name("Combo Tiện Lợi B2C & Set Mẫu B2B").description(
                                                "Combo picnic ngoài trời gia đình trọn gói và bộ mẫu dùng thử toàn diện cho quán ăn F&B")
                                                .isActive(true).build());
                for (Category cat : list) {
                        Category saved = categoryRepository.findByName(cat.getName())
                                        .orElseGet(() -> categoryRepository.save(cat));
                        map.put(saved.getName(), saved);
                }
                log.info("5. Khởi tạo Categories cốt lõi hoàn tất (6 danh mục).");
                return map;
        }

        // =================================================================================
        // 6. PRODUCTS & INVENTORIES (24 SKUs)
        // =================================================================================
        private Map<String, Product> seedProducts(Map<String, Category> categories,
                        Map<String, Brand> brands,
                        Map<String, Certification> certs) {
                Map<String, Product> productMap = new HashMap<>();

                // Helper specs
                Category cBoxes = categories.get("Hộp Bã Mía & Khay Bã Mía");
                Category cBowls = categories.get("Tô, Bát & Đĩa Sinh Học");
                Category cCups = categories.get("Ly, Cốc & Ống Hút Sinh Học");
                Category cCutlery = categories.get("Dao, Muỗng, Nĩa & Đũa Dùng 1 Lần");
                Category cBags = categories.get("Bao Bì Mang Về & Phụ Kiện");
                Category cCombos = categories.get("Combo Tiện Lợi B2C & Set Mẫu B2B");

                Brand bEcoPack = brands.get("EcoPack Solutions");
                Brand bGreenTable = brands.get("GreenTable Ware");
                Brand bKraft = brands.get("KraftPaper Eco");
                Brand bBamboo = brands.get("BambooEco Kitchen");
                Brand bBioStraw = brands.get("BioStraw Vietnam");

                // ================================================================
                // NGUỒN ẢNH: Pexels (verified thật, free, hotlink được).
                // Category Hộp/Khay + Ly/Cốc + Túi đã đổi sang ảnh khớp chủ đề "eco food
                // packaging".
                // Category Tô/Đĩa, Dao-Muỗng-Nĩa, Combo CHƯA tìm được ảnh free khớp thật sự
                // (chỉ có trên iStock/Getty trả phí) -> tạm giữ url gốc, nên thay bằng ảnh
                // nhà cung cấp thật hoặc tự chụp khi lên production.
                // ================================================================

                // 1. Hộp Cơm Bã Mía 1 Ngăn 600ml Chữ Nhật
                createProductIfAbsent(productMap,
                                "Hộp Cơm Bã Mía 1 Ngăn 600ml Chữ Nhật",
                                "Hộp cơm 1 ngăn sản xuất từ 100% sợi bã mía ép nhiệt tự nhiên, không chứa chất gây ung thư PFAS. Chịu nhiệt độ từ -20°C đến 120°C, sử dụng an toàn trong lò vi sóng và tủ đông. Chống thấm dầu mỡ và nước sốt nóng cực tốt. Quy cách: B2C đóng gói 50 cái/bọc, B2B thùng 1000 cái. Thích hợp cho cơm văn phòng, món xào, mì Ý.",
                                new BigDecimal("115000"), new BigDecimal("140000"), 5,
                                "100% bã mía tự nhiên, chịu nhiệt -20°C ~ 120°C, an toàn lò vi sóng",
                                cBoxes, bEcoPack,
                                List.of(certs.get("FDA Food Contact Safe"), certs.get("BPI Compostable")),
                                List.of("https://i.pinimg.com/736x/46/a6/d3/46a6d3af46c8ac256128534b9699ef99.jpg"),
                                250);

                // 2. Hộp Bã Mía 2 Ngăn 800ml (Cơm + Thức Ăn)
                createProductIfAbsent(productMap,
                                "Hộp Bã Mía 2 Ngăn 800ml (Cơm + Thức Ăn)",
                                "Thiết kế 2 ngăn tiện lợi chia tỉ lệ 60:40 giúp phân tách cơm và thức ăn mặn không bị lẫn hương vị. Nắp cài thông minh chắc chắn chống tràn khi di chuyển xe máy. Đạt chứng chỉ phân hủy sinh học hoàn toàn sau 45 ngày ủ đất.",
                                new BigDecimal("135000"), new BigDecimal("165000"), 5,
                                "Bã mía nguyên sinh, 2 ngăn tách biệt, chịu dầu mỡ sôi 120°C",
                                cBoxes, bEcoPack,
                                List.of(certs.get("FDA Food Contact Safe"), certs.get("TÜV Austria OK Compost")),
                                List.of("https://i.pinimg.com/736x/ac/c3/b5/acc3b568bd8addf86d2442157a9e8794.jpg"),
                                180);

                // 3. Hộp Cơm Bã Mía 3 Ngăn 1000ml Định Lượng Lớn
                createProductIfAbsent(productMap,
                                "Hộp Cơm Bã Mía 3 Ngăn 1000ml Định Lượng Lớn",
                                "Hộp cơm 3 ngăn chuyên dùng cho các suất cơm văn phòng cao cấp, cơm tấm, suất ăn dinh dưỡng. Ngăn cơm lớn cùng 2 ngăn món mặn và rau riêng biệt. Chất liệu bã mía dập nổi dày dặn, chịu lực xếp chồng 5 tầng khi giao hàng.",
                                new BigDecimal("155000"), new BigDecimal("190000"), 5,
                                "100% sợi bã mía ép nhiệt cao tần, định lượng lớn 1000ml",
                                cBoxes, bGreenTable,
                                List.of(certs.get("FDA Food Contact Safe"), certs.get("ISO 22000 / HACCP")),
                                List.of("https://i.pinimg.com/736x/07/00/c8/0700c8044fc30a9b8279af10dc7f3d59.jpg"),
                                200);

                // 4. Hộp Bã Mía Vuông Đựng Burger / Bánh Cake 450ml
                createProductIfAbsent(productMap,
                                "Hộp Bã Mía Vuông Đựng Burger / Bánh Cake 450ml",
                                "Hộp bã mía dáng vuông dạng vỏ sò (clamshell) khóa gập tiện dụng, chuyên dụng cho burger, bánh ngọt bento cake Hàn Quốc, sandwich, xôi nóng. Thoát hơi ẩm tốt giúp giữ lớp vỏ burger giòn ngon không bị nhũn sũng nước.",
                                new BigDecimal("95000"), new BigDecimal("120000"), 5,
                                "Bã mía sinh học, khóa gập vỏ sò, giữ nhiệt tốt",
                                cBoxes, bEcoPack,
                                List.of(certs.get("BPI Compostable"), certs.get("SGS Tested - Heavy Metal Free")),
                                List.of("https://i.pinimg.com/736x/54/ab/b1/54abb11d874bdcb4818bf2282b2d3a20.jpg"),
                                300);

                // 5. Hộp Bento 4 Ngăn Bã Mía Kèm Nắp Trong PET
                createProductIfAbsent(productMap,
                                "Hộp Bento 4 Ngăn Bã Mía Kèm Nắp Trong PET",
                                "Sự kết hợp hoàn hảo giữa đáy bã mía sinh học sang trọng và nắp trong suốt cao cấp chống đọng sương, giúp khách hàng quan sát trọn vẹn món ăn bắt mắt. Phù hợp cho nhà hàng Nhật Bản, suất ăn healthy, sushi, cơm văn phòng cao cấp.",
                                new BigDecimal("110000"), new BigDecimal("135000"), 4,
                                "Đáy bã mía chịu nhiệt + Nắp trong suốt chống mờ sương",
                                cBoxes, bGreenTable,
                                List.of(certs.get("FDA Food Contact Safe")),
                                List.of("https://i.pinimg.com/736x/c4/10/1f/c4101f0f192167547f7a188fb541ce68.jpg"),
                                120);

                // 6. Khay Bã Mía 4 Ngăn Tiện Lợi Đựng Suất Ăn Catering
                createProductIfAbsent(productMap,
                                "Khay Bã Mía 4 Ngăn Tiện Lợi Đựng Suất Ăn Catering",
                                "Khay ăn 4 ngăn định hình phục vụ sự kiện, tiệc buffet đứng, bếp ăn trường học, bệnh viện hoặc khu công nghiệp. Bề mặt cứng cáp, dễ bưng bê và an toàn tuyệt đối khi tiếp xúc thức ăn vừa nấu chín.",
                                new BigDecimal("125000"), new BigDecimal("150000"), 5,
                                "Bã mía nén mật độ cao, 4 ngăn cân đối",
                                cBoxes, bEcoPack,
                                List.of(certs.get("BPI Compostable"), certs.get("ISO 22000 / HACCP")),
                                List.of("https://i.pinimg.com/736x/06/53/d9/0653d9e0449df98aa83f56f52dc153a7.jpg"),
                                160);

                // 7. Tô Bã Mía Tròn 750ml Kèm Nắp Bã Mía Chống Tràn
                // TODO: chưa có ảnh Pexels free khớp "tô/bát bã mía" -> đang tạm giữ ảnh gốc
                // (tô sứ generic)
                createProductIfAbsent(productMap,
                                "Tô Bã Mía Tròn 750ml Kèm Nắp Bã Mía Chống Tràn",
                                "Tô tròn dung tích 750ml kèm nắp khít chuyên dụng cho các món nước nóng như bún bò, phở bò, cháo dinh dưỡng, hủ tiếu. Giữ nhiệt lâu, thành tô dày không gây bỏng tay khi cầm.",
                                new BigDecimal("165000"), new BigDecimal("200000"), 5,
                                "100% bã mía, nắp chống rò rỉ nước lèo nóng 100°C",
                                cBowls, bGreenTable,
                                List.of(certs.get("FDA Food Contact Safe"), certs.get("TÜV Austria OK Compost")),
                                List.of("https://i.pinimg.com/1200x/79/05/51/7905511d4431e1407c7b24b8d9c152cb.jpg"),
                                220);

                // 8. Tô Giấy Kraft Tròn 1000ml Kèm Nắp PP Thoát Khí
                createProductIfAbsent(productMap,
                                "Tô Giấy Kraft Tròn 1000ml Kèm Nắp PP Thoát Khí",
                                "Tô giấy kraft nâu trơn định lượng 300gsm phủ màng tráng sinh học PLA ngô chống thấm dầu nước. Nắp trong có lỗ thông hơi chống phồng rộp. Phù hợp cho món nước dung tích lớn, salad trộn sốt, poke bowl.",
                                new BigDecimal("175000"), new BigDecimal("210000"), 5,
                                "Giấy kraft tự nhiên tráng màng PLA sinh học, nắp có lỗ thoát hơi",
                                cBowls, bKraft,
                                List.of(certs.get("FSC Certified"), certs.get("FDA Food Contact Safe")),
                                List.of("https://i.pinimg.com/1200x/52/16/e3/5216e3eccd659ab0031af69ceaf0cd90.jpg"),
                                190);

                // 9. Tô Bã Mía Nhỏ 500ml Đựng Chè / Súp / Kem
                createProductIfAbsent(productMap,
                                "Tô Bã Mía Nhỏ 500ml Đựng Chè / Súp / Kem",
                                "Kích thước nhỏ gọn 500ml hoàn hảo cho các món khai vị súp cua, chè thảo mộc, tráng miệng, kem tươi hoặc cháo trẻ em. Thân thiện môi trường, phân hủy nhanh.",
                                new BigDecimal("105000"), new BigDecimal("130000"), 5,
                                "Sợi bã mía tự nhiên, dùng tốt cho cả đồ lạnh và nóng",
                                cBowls, bEcoPack,
                                List.of(certs.get("BPI Compostable")),
                                List.of("https://i.pinimg.com/1200x/0a/1d/be/0a1dbe118d8416db9b3af32ed314abe1.jpg"),
                                280);

                // 10. Đĩa Giấy Bã Mía Tròn 23cm (Size L) Phục Vụ Tiệc
                createProductIfAbsent(productMap,
                                "Đĩa Giấy Bã Mía Tròn 23cm (Size L) Phục Vụ Tiệc",
                                "Đĩa tròn bã mía đường kính 23cm chịu lực tốt, mép đĩa dập gân chắc chắn không bị võng gãy khi gắp nhiều món nướng, hải sản, bít tết trong các bữa tiệc BBQ ngoài trời.",
                                new BigDecimal("85000"), new BigDecimal("110000"), 5,
                                "Bã mía hữu cơ ép chặt, dày 1.5mm, chịu lực tốt",
                                cBowls, bGreenTable,
                                List.of(certs.get("FDA Food Contact Safe"), certs.get("SGS Tested - Heavy Metal Free")),
                                List.of("https://i.pinimg.com/736x/30/7f/e0/307fe0eaad82aa61fcd3c6a7d8e93d62.jpg"),
                                350);

                // 11. Đĩa Bã Mía Vuông 18cm Hiện Đại Cho Quán Bánh & Tiệc
                createProductIfAbsent(productMap,
                                "Đĩa Bã Mía Vuông 18cm Hiện Đại Cho Quán Bánh & Tiệc",
                                "Kiểu dáng vuông bo góc hiện đại mang lại cảm giác cao cấp và tinh tế khi phục vụ bánh ngọt, món canapé, finger food tại các quán cà phê và tiệc hội nghị.",
                                new BigDecimal("75000"), new BigDecimal("95000"), 5,
                                "Bã mía cao cấp, màu trắng ngà tự nhiên, kiểu dáng vuông sang trọng",
                                cBowls, bGreenTable,
                                List.of(certs.get("BPI Compostable")),
                                List.of("https://i.pinimg.com/1200x/b7/10/36/b71036dd8175a56ca58c0810387ae6a4.jpg"),
                                300);

                // 12. Ly Giấy Kraft 2 Lớp Cách Nhiệt 12oz (360ml)
                createProductIfAbsent(productMap,
                                "Ly Giấy Kraft 2 Lớp Cách Nhiệt 12oz (360ml)",
                                "Ly giấy cấu tạo 2 lớp giấy kraft có khoang đệm không khí ở giữa, giúp cầm đồ uống nóng như cà phê latte, trà nóng mà không bị bỏng tay, loại bỏ hoàn toàn nhu cầu sử dụng tay cầm bọc giấy phụ.",
                                new BigDecimal("95000"), new BigDecimal("120000"), 5,
                                "Giấy kraft 2 lớp cách nhiệt, màng tráng sinh học",
                                cCups, bKraft,
                                List.of(certs.get("FSC Certified"), certs.get("FDA Food Contact Safe")),
                                List.of("https://i.pinimg.com/736x/3b/b0/69/3bb06913f6465bfa06d4a30432ea326d.jpg"),
                                400);

                // 13. Ly Giấy Kraft Uống Nước Lạnh 16oz (500ml) Kèm Nắp Cầu
                createProductIfAbsent(productMap,
                                "Ly Giấy Kraft Uống Nước Lạnh 16oz (500ml) Kèm Nắp Cầu",
                                "Ly giấy tráng màng chống thấm 2 mặt (trong và ngoài), ngăn chặn hiện tượng đọng sương làm mềm thân ly khi đựng thức uống nhiều đá như trà sữa, trà trái cây, sinh tố. Nắp cầu tiện lợi cho kem béo.",
                                new BigDecimal("110000"), new BigDecimal("135000"), 5,
                                "Giấy kraft tráng 2 mặt chống đọng sương lạnh",
                                cCups, bKraft,
                                List.of(certs.get("FSC Certified"), certs.get("BPI Compostable")),
                                List.of("https://i.pinimg.com/736x/dd/ae/a8/ddaea8dab78f6d12da86b5891d3b8648.jpg"),
                                320);

                // 14. Hộp 100 Ống Hút Cỏ Bàng Tự Nhiên 20cm (Phi 6-8mm)
                createProductIfAbsent(productMap,
                                "Hộp 100 Ống Hút Cỏ Bàng Tự Nhiên 20cm (Phi 6-8mm)",
                                "Ống hút làm từ cỏ bàng tự nhiên vùng Đồng Tháp Mười, sấy khô tiệt trùng bằng công nghệ tia cực tím UV. Giữ được độ cứng cáp suốt 6 tiếng trong đồ uống, thơm nhẹ mùi thảo mộc thiên nhiên, tự phân hủy sau khi dùng.",
                                new BigDecimal("55000"), new BigDecimal("70000"), 5,
                                "100% cỏ bàng tự nhiên sấy khô, không hóa chất bảo quản",
                                cCups, bBioStraw,
                                List.of(certs.get("FDA Food Contact Safe"), certs.get("TÜV Austria OK Compost")),
                                List.of("https://i.pinimg.com/1200x/a8/9f/d6/a89fd68b4c1b356ff1113236bb5399c3.jpg"),
                                500);

                // 15. Hộp 100 Ống Hút Bã Mía Tự Nhiên Phi 12mm (Trà Sữa Trân Châu)
                createProductIfAbsent(productMap,
                                "Hộp 100 Ống Hút Bã Mía Tự Nhiên Phi 12mm (Trà Sữa Trân Châu)",
                                "Ống hút cỡ lớn phi 12mm chuyên dụng hút trân châu, thạch, pudding trà sữa. Sản xuất từ sợi bã mía kết hợp tinh bột mì lên men sinh học, đầu vát nhọn dễ cắm xuyên qua nắp màng ép dán ly.",
                                new BigDecimal("75000"), new BigDecimal("95000"), 5,
                                "Sợi bã mía kết hợp tinh bột sắn sinh học, đường kính phi 12mm",
                                cCups, bBioStraw,
                                List.of(certs.get("BPI Compostable"), certs.get("SGS Tested - Heavy Metal Free")),
                                List.of("https://i.pinimg.com/736x/d1/77/13/d17713a799d7a17cfd22db8aa26c78ab.jpg"),
                                420);

                // 16. Bộ 50 Đũa Tre Tự Nhiên Bọc Giấy Tiệt Trùng Kháng Khuẩn
                // TODO: chưa có ảnh Pexels free khớp "đũa/dao muỗng nĩa gỗ" -> đang tạm giữ ảnh
                // gốc
                createProductIfAbsent(productMap,
                                "Bộ 50 Đũa Tre Tự Nhiên Bọc Giấy Tiệt Trùng Kháng Khuẩn",
                                "Đũa làm từ tre rừng trồng tự nhiên già trên 3 năm tuổi, được vát gọt nhẵn bóng không xơ dăm. Từng đôi đũa được bọc kín trong màng giấy tiệt trùng riêng biệt đảm bảo an toàn vệ sinh thực phẩm tối đa cho khách ăn uống.",
                                new BigDecimal("35000"), new BigDecimal("45000"), 5,
                                "Tre tự nhiên rừng trồng, sấy tiệt trùng UV, bọc màng giấy riêng",
                                cCutlery, bBamboo,
                                List.of(certs.get("FSC Certified"), certs.get("ISO 22000 / HACCP")),
                                List.of("https://i.pinimg.com/1200x/6b/b9/96/6bb9965da28ec93fbccbd0fcebdabd92.jpg"),
                                600);

                // 17. Bộ 100 Muỗng Gỗ Bạch Dương Tự Nhiên 16cm
                createProductIfAbsent(productMap,
                                "Bộ 100 Muỗng Gỗ Bạch Dương Tự Nhiên 16cm",
                                "Muỗng gỗ dùng 1 lần chất liệu gỗ bạch dương nhập khẩu nguồn gốc bền vững. Gia công ép nhiệt tạo lòng sâu tiện lợi, bề mặt xử lý mịn màng không tẩm chất tẩy trắng lưu huỳnh độc hại.",
                                new BigDecimal("65000"), new BigDecimal("85000"), 5,
                                "Gỗ bạch dương tự nhiên 100%, dài 16cm, mép mài mịn",
                                cCutlery, bBamboo,
                                List.of(certs.get("FSC Certified"), certs.get("FDA Food Contact Safe")),
                                List.of("https://i.pinimg.com/1200x/82/6d/0a/826d0a26443ff8cbc9ccdfb3d4d8646b.jpg"),
                                450);

                // 18. Bộ 100 Nĩa Gỗ Bạch Dương Dùng 1 Lần 16cm
                createProductIfAbsent(productMap,
                                "Bộ 100 Nĩa Gỗ Bạch Dương Dùng 1 Lần 16cm",
                                "Nĩa gỗ 4 răng cứng cáp, đầu răng vát sắc sảo giúp xiên thịt nướng, xúc xích, trái cây, bánh ngọt dễ dàng mà không bị gãy giòn.",
                                new BigDecimal("65000"), new BigDecimal("85000"), 5,
                                "Gỗ bạch dương tự nhiên cứng cáp, an toàn cho trẻ em",
                                cCutlery, bBamboo,
                                List.of(certs.get("FSC Certified"), certs.get("FDA Food Contact Safe")),
                                List.of("https://i.pinimg.com/736x/14/1a/6d/141a6d1f781eafb7a951e0054eabec34.jpg"),
                                450);

                // 19. Bộ Dao - Muỗng - Nĩa Gỗ Bọc Túi Giấy Tiện Lợi (Set 50 Bộ)
                createProductIfAbsent(productMap,
                                "Bộ Dao - Muỗng - Nĩa Gỗ Bọc Túi Giấy Tiện Lợi (Set 50 Bộ)",
                                "Bộ kit 3 món dao muỗng nĩa gỗ kèm theo khăn giấy tre và tăm nha khoa bọc sẵn trong túi giấy kín tiệt trùng. Giải pháp cực kỳ tiện lợi và chuyên nghiệp cho các đơn hàng takeaway cao cấp.",
                                new BigDecimal("95000"), new BigDecimal("120000"), 5,
                                "Gỗ bạch dương + Túi giấy kraft đóng gói trọn bộ vệ sinh",
                                cCutlery, bBamboo,
                                List.of(certs.get("FSC Certified"), certs.get("ISO 22000 / HACCP")),
                                List.of("https://i.pinimg.com/736x/74/84/b0/7484b0d554c8ba8b16576e5b6e65a7ec.jpg"),
                                250);

                // 20. Túi Giấy Kraft Có Quai Xoắn Đựng Thức Ăn Takeaway (Size M)
                createProductIfAbsent(productMap,
                                "Túi Giấy Kraft Có Quai Xoắn Đựng Thức Ăn Takeaway (Size M)",
                                "Túi giấy kraft nâu nguyên sinh định lượng dày dặn 120gsm, quai xoắn chắc chắn chịu tải trọng lên tới 5kg. Đáy vuông vững chãi giúp túi tự đứng thẳng khi đóng gói thức ăn mang đi.",
                                new BigDecimal("85000"), new BigDecimal("105000"), 5,
                                "Giấy kraft tái sinh định lượng 120gsm, quai xoắn chịu lực",
                                cBags, bKraft,
                                List.of(certs.get("FSC Certified")),
                                List.of("https://i.pinimg.com/1200x/fb/87/00/fb8700601b7377db172cf2c619b56b9b.jpg"),
                                380);

                // 21. Túi Giấy Kraft Đáy Vuông Đựng 2 Hộp Cơm Văn Phòng (Size L)
                createProductIfAbsent(productMap,
                                "Túi Giấy Kraft Đáy Vuông Đựng 2 Hộp Cơm Văn Phòng (Size L)",
                                "Thiết kế đáy nở rộng 15cm chuyên biệt để xếp chồng 2-3 hộp cơm bã mía hoặc tô bún phở mà không bị nghiêng đổ nước sốt khi bưu tá giao hàng bằng xe máy.",
                                new BigDecimal("95000"), new BigDecimal("120000"), 5,
                                "Giấy kraft chống ẩm, đáy vuông mở rộng 15cm",
                                cBags, bKraft,
                                List.of(certs.get("FSC Certified")),
                                List.of("https://i.pinimg.com/1200x/f0/16/91/f0169190b13ed78205a4da230ed5bcb1.jpg"),
                                320);

                // 22. Quai Xách Ly Sinh Học Từ Bã Mía (Dùng Cho 1 Ly & 2 Ly)
                createProductIfAbsent(productMap,
                                "Quai Xách Ly Sinh Học Từ Bã Mía (Dùng Cho 1 Ly & 2 Ly)",
                                "Sợi bã mía dẻo dai thay thế hoàn toàn túi nilon đựng ly nước mang đi. Thiết kế móc cài thông minh giữ chặt miệng ly cà phê, trà sữa, tự phân hủy sau 30 ngày trong môi trường đất.",
                                new BigDecimal("45000"), new BigDecimal("60000"), 5,
                                "Sợi bã mía tự nhiên dẻo dai, chịu tải 2 ly nước đá lớn",
                                cBags, bEcoPack,
                                List.of(certs.get("BPI Compostable"), certs.get("TÜV Austria OK Compost")),
                                List.of("https://i.pinimg.com/736x/53/a3/85/53a385b4b74ef540aeca4c0b745b9d00.jpg"),
                                500);

                // 23. Combo Tiệc Sinh Thái Gia Đình / Picnic Ngoài Trời (Dành Cho 6-8 Người)
                // TODO: chưa có ảnh Pexels free khớp "combo set tableware" -> đang tạm giữ ảnh
                // gốc
                createProductIfAbsent(productMap,
                                "Combo Tiệc Sinh Thái Gia Đình / Picnic Ngoài Trời (Dành Cho 6-8 Người)",
                                "Set trọn gói 50 món đồ dùng ăn uống sinh học gồm: 10 hộp cơm bã mía, 10 đĩa bã mía 23cm, 10 ly kraft 2 lớp, 10 bộ muỗng nĩa gỗ bạch dương và 10 ống hút cỏ bàng. Tiện lợi tối đa cho chuyến dã ngoại xanh cùng gia đình.",
                                new BigDecimal("210000"), new BigDecimal("260000"), 5,
                                "Trọn bộ đồ dùng sinh học phân hủy 100% cho tiệc 6-8 người",
                                cCombos, bGreenTable,
                                List.of(certs.get("FDA Food Contact Safe"), certs.get("BPI Compostable"),
                                                certs.get("FSC Certified")),
                                List.of("https://i.pinimg.com/1200x/0e/83/b5/0e83b51fdd439a631a7ce92aa5bce7ed.jpg"),
                                80);

                // 24. Set Mẫu Dùng Thử Trọn Bộ F&B Cho Quán Ăn & Cafe (B2B Sample Kit)
                createProductIfAbsent(productMap,
                                "Set Mẫu Dùng Thử Trọn Bộ F&B Cho Quán Ăn & Cafe (B2B Sample Kit)",
                                "Thùng mẫu thử nghiệm toàn diện dành cho chủ nhà hàng, quán ăn, quán cà phê chuẩn bị chuyển đổi xanh. Chứa đầy đủ 15 mẫu hộp bã mía, tô bún phở, ly kraft, ống hút bã mía và bảng báo giá sỉ chiết khấu theo số lượng thùng.",
                                new BigDecimal("99000"), new BigDecimal("150000"), 5,
                                "Bộ kít 15 sản phẩm mẫu chuẩn F&B kèm bảng giá sỉ & chứng chỉ an toàn",
                                cCombos, bEcoPack,
                                List.of(certs.get("FDA Food Contact Safe"), certs.get("ISO 22000 / HACCP")),
                                List.of("https://i.pinimg.com/1200x/a4/32/a6/a432a658072630f5d03c3fc313085f8a.jpg"),
                                50);

                log.info("6. Khởi tạo 24 SKUs Sản phẩm bao bì & đồ dùng ăn uống sinh học hoàn tất.");
                return productMap;
        }

        private void createProductIfAbsent(
                        Map<String, Product> productMap,
                        String name,
                        String description,
                        BigDecimal price,
                        BigDecimal originalPrice,
                        int ecoScore,
                        String materialInfo,
                        Category category,
                        Brand brand,
                        List<Certification> certifications,
                        List<String> imageUrls,
                        int stockQuantity) {
                Product product = productRepository.findByName(name).orElseGet(() -> {
                        Product p = Product.builder()
                                        .name(name)
                                        .description(description)
                                        .sellingPrice(price)
                                        .originalPrice(originalPrice)
                                        .ecoScore(ecoScore)
                                        .materialInfo(materialInfo)
                                        .category(category)
                                        .brand(brand)
                                        .certifications(new HashSet<>(certifications))
                                        .isVisible(true)
                                        .build();

                        Product saved = productRepository.save(p);

                        // Images
                        int order = 1;
                        for (String url : imageUrls) {
                                ProductImage img = ProductImage.builder()
                                                .product(saved)
                                                .imageUrl(url)
                                                .isPrimary(order == 1)
                                                .displayOrder(order++)
                                                .build();
                                productImageRepository.save(img);
                        }

                        // Inventory
                        Inventory inv = Inventory.builder()
                                        .product(saved)
                                        .quantity(stockQuantity)
                                        .build();
                        inventoryRepository.save(inv);

                        return saved;
                });

                productMap.put(name, product);
        }

        // =================================================================================
        // 7. POLICIES
        // =================================================================================
        private void seedPolicies(Map<String, Category> categories, Map<String, Product> products) {
                // Global Return Policy
                if (policyRepository.findFirstByProductIdIsNullAndCategoryIdIsNullAndPolicyTypeAndIsActiveTrue(
                                PolicyType.RETURN).isEmpty()) {
                        policyRepository.save(Policy.builder()
                                        .name("Chính sách Đổi trả Bao bì Toàn sàn")
                                        .policyType(PolicyType.RETURN)
                                        .durationDays(7)
                                        .shippingFeeBearer(FeeBearer.SHOP)
                                        .conditionsDescription(
                                                        "Hỗ trợ đổi trả miễn phí trong 7 ngày kể từ khi nhận hàng đối với sản phẩm bao bì bị lỗi kỹ thuật, biến dạng, dập vỡ khi vận chuyển hoặc giao sai quy cách.")
                                        .isActive(true)
                                        .build());
                }

                // Global Warranty / Safety Policy
                if (policyRepository.findFirstByProductIdIsNullAndCategoryIdIsNullAndPolicyTypeAndIsActiveTrue(
                                PolicyType.WARRANTY).isEmpty()) {
                        policyRepository.save(Policy.builder()
                                        .name("Chính sách Bảo hành & An toàn Thực phẩm Toàn sàn")
                                        .policyType(PolicyType.WARRANTY)
                                        .durationDays(180)
                                        .shippingFeeBearer(FeeBearer.SHOP)
                                        .conditionsDescription(
                                                        "Cam kết 100% nguyên liệu tự nhiên đạt chuẩn FDA. Bồi thường và hỗ trợ đổi mới nếu phát hiện sản phẩm thôi nhiễm hóa chất độc hại trong vòng 6 tháng.")
                                        .isActive(true)
                                        .build());
                }

                // Category Policy for Hộp Bã Mía & Khay Bã Mía
                Category cBoxes = categories.get("Hộp Bã Mía & Khay Bã Mía");
                if (cBoxes != null && policyRepository
                                .findFirstByCategoryIdAndPolicyTypeAndIsActiveTrue(cBoxes.getId(), PolicyType.RETURN)
                                .isEmpty()) {
                        policyRepository.save(Policy.builder()
                                        .name("Chính sách Đổi trả Hộp Bã Mía F&B")
                                        .category(cBoxes)
                                        .policyType(PolicyType.RETURN)
                                        .durationDays(14)
                                        .shippingFeeBearer(FeeBearer.SHOP)
                                        .conditionsDescription(
                                                        "Đổi mới miễn phí tận nơi trong 14 ngày cho các quán ăn và doanh nghiệp nếu hộp bã mía bị mềm đáy hoặc nắp không khít khi đựng đồ ăn nóng dưới 120°C.")
                                        .isActive(true)
                                        .build());
                }

                // Product Policy for SKU 1
                Product sku1 = products.get("Hộp Cơm Bã Mía 1 Ngăn 600ml Chữ Nhật");
                if (sku1 != null && policyRepository
                                .findFirstByProductIdAndPolicyTypeAndIsActiveTrue(sku1.getId(), PolicyType.RETURN)
                                .isEmpty()) {
                        policyRepository.save(Policy.builder()
                                        .name("Cam kết Chất lượng Hộp Cơm Bã Mía 600ml")
                                        .product(sku1)
                                        .policyType(PolicyType.RETURN)
                                        .durationDays(30)
                                        .shippingFeeBearer(FeeBearer.SHOP)
                                        .conditionsDescription(
                                                        "Cam kết dùng thử 30 ngày cho các đơn vị kinh doanh cơm văn phòng. Đổi trả ngay nếu không đáp ứng khả năng dùng lò vi sóng.")
                                        .isActive(true)
                                        .build());
                }

                log.info("7. Khởi tạo Chính sách Đổi trả & Bảo hành (Global, Category, Product) hoàn tất.");
        }

        // =================================================================================
        // 8. ORDERS & ORDER ITEMS & PAYMENTS
        // =================================================================================
        private Map<String, Order> seedOrders(Map<String, User> users, Map<String, Product> products) {
                Map<String, Order> orderMap = new HashMap<>();

                User customer = users.get("customer");
                User b2b = users.get("b2bPartner");
                User thuHa = users.get("thuHa");

                Product pBox1 = products.get("Hộp Cơm Bã Mía 1 Ngăn 600ml Chữ Nhật");
                Product pBowl750 = products.get("Tô Bã Mía Tròn 750ml Kèm Nắp Bã Mía Chống Tràn");
                Product pCup12 = products.get("Ly Giấy Kraft 2 Lớp Cách Nhiệt 12oz (360ml)");
                Product pChopsticks = products.get("Bộ 50 Đũa Tre Tự Nhiên Bọc Giấy Tiệt Trùng Kháng Khuẩn");
                Product pComboPicnic = products
                                .get("Combo Tiệc Sinh Thái Gia Đình / Picnic Ngoài Trời (Dành Cho 6-8 Người)");
                Product pSampleKit = products.get("Set Mẫu Dùng Thử Trọn Bộ F&B Cho Quán Ăn & Cafe (B2B Sample Kit)");
                Product pBurger = products.get("Hộp Bã Mía Vuông Đựng Burger / Bánh Cake 450ml");

                // Order 1: COMPLETED (customer, VNPAY, PAID, 280,000 đ)
                String code1 = "ECO-ORD-20260901-001";
                if (!orderRepository.existsByOrderCode(code1) && customer != null && pBox1 != null
                                && pBowl750 != null) {
                        Order order1 = Order.builder()
                                        .user(customer)
                                        .orderCode(code1)
                                        .status(OrderStatus.COMPLETED)
                                        .paymentMethod(PaymentMethod.VNPAY)
                                        .paymentStatus(PaymentStatus.PAID)
                                        .totalAmount(new BigDecimal("280000"))
                                        .recipientName("Nguyễn Văn Hùng")
                                        .recipientPhone("0922222222")
                                        .deliveryAddress(
                                                        "128 Nguyễn Đình Chiểu, Phường Võ Thị Sáu, Quận 3, TP. Hồ Chí Minh")
                                        .orderedAt(LocalDateTime.now().minusDays(12))
                                        .confirmedAt(LocalDateTime.now().minusDays(11))
                                        .completedAt(LocalDateTime.now().minusDays(8))
                                        .paidAt(LocalDateTime.now().minusDays(12))
                                        .build();

                        order1 = orderRepository.save(order1);

                        OrderItem item1 = OrderItem.builder()
                                        .order(order1)
                                        .product(pBox1)
                                        .productName(pBox1.getName())
                                        .unitPrice(pBox1.getSellingPrice())
                                        .quantity(1)
                                        .lineTotal(pBox1.getSellingPrice())
                                        .returnEligibleUntil(LocalDateTime.now().plusDays(22))
                                        .warrantyEligibleUntil(LocalDateTime.now().plusDays(172))
                                        .returnStatus("NONE")
                                        .build();

                        OrderItem item2 = OrderItem.builder()
                                        .order(order1)
                                        .product(pBowl750)
                                        .productName(pBowl750.getName())
                                        .unitPrice(pBowl750.getSellingPrice())
                                        .quantity(1)
                                        .lineTotal(pBowl750.getSellingPrice())
                                        .returnEligibleUntil(LocalDateTime.now().plusDays(22))
                                        .warrantyEligibleUntil(LocalDateTime.now().plusDays(172))
                                        .returnStatus("NONE")
                                        .build();

                        order1.getItems().add(item1);
                        order1.getItems().add(item2);
                        orderItemRepository.saveAll(List.of(item1, item2));

                        paymentTransactionRepository.save(PaymentTransaction.builder()
                                        .order(order1)
                                        .paymentRef("VNPAY-REF-001-"
                                                        + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                                        .gateway(PaymentGateway.VNPAY)
                                        .amount(order1.getTotalAmount())
                                        .gatewayTransactionNo("VNPAY-TRANS-14890211")
                                        .status(PaymentTransactionStatus.SUCCESS)
                                        .rawResponse("{\"vnp_ResponseCode\":\"00\",\"vnp_TransactionStatus\":\"00\"}")
                                        .build());

                        orderMap.put("order1", order1);
                } else {
                        orderRepository.findByOrderCode(code1).ifPresent(o -> orderMap.put("order1", o));
                }

                // Order 2: COMPLETED B2B Sỉ (b2bPartner, VNPAY, PAID, 5,850,000 đ)
                String code2 = "ECO-ORD-20260905-002";
                if (!orderRepository.existsByOrderCode(code2) && b2b != null && pBox1 != null && pCup12 != null
                                && pChopsticks != null) {
                        Order order2 = Order.builder()
                                        .user(b2b)
                                        .orderCode(code2)
                                        .status(OrderStatus.COMPLETED)
                                        .paymentMethod(PaymentMethod.VNPAY)
                                        .paymentStatus(PaymentStatus.PAID)
                                        .totalAmount(new BigDecimal("5850000"))
                                        .recipientName("Bếp Xanh Takeaway - Kho Tổng")
                                        .recipientPhone("0933333333")
                                        .deliveryAddress("88 Pasteur, Phường Bến Nghé, Quận 1, TP. Hồ Chí Minh")
                                        .orderedAt(LocalDateTime.now().minusDays(8))
                                        .confirmedAt(LocalDateTime.now().minusDays(7))
                                        .completedAt(LocalDateTime.now().minusDays(5))
                                        .paidAt(LocalDateTime.now().minusDays(8))
                                        .build();

                        order2 = orderRepository.save(order2);

                        // Item 1: 2 thùng hộp cơm bã mía (giá sỉ 1,950,000đ/thùng x 2 = 3,900,000đ)
                        OrderItem item1 = OrderItem.builder()
                                        .order(order2)
                                        .product(pBox1)
                                        .productName(pBox1.getName() + " [Quy cách B2B: Thùng 1000 cái]")
                                        .unitPrice(new BigDecimal("1950000"))
                                        .quantity(2)
                                        .lineTotal(new BigDecimal("3900000"))
                                        .returnEligibleUntil(LocalDateTime.now().plusDays(25))
                                        .warrantyEligibleUntil(LocalDateTime.now().plusDays(175))
                                        .returnStatus("NONE")
                                        .build();

                        // Item 2: 1 thùng ly giấy kraft 2 lớp (1,650,000đ/thùng)
                        OrderItem item2 = OrderItem.builder()
                                        .order(order2)
                                        .product(pCup12)
                                        .productName(pCup12.getName() + " [Quy cách B2B: Thùng 1000 cái]")
                                        .unitPrice(new BigDecimal("1650000"))
                                        .quantity(1)
                                        .lineTotal(new BigDecimal("1650000"))
                                        .returnEligibleUntil(LocalDateTime.now().plusDays(25))
                                        .warrantyEligibleUntil(LocalDateTime.now().plusDays(175))
                                        .returnStatus("NONE")
                                        .build();

                        // Item 3: 10 gói đũa tre (30,000đ/gói x 10 = 300,000đ)
                        OrderItem item3 = OrderItem.builder()
                                        .order(order2)
                                        .product(pChopsticks)
                                        .productName(pChopsticks.getName())
                                        .unitPrice(new BigDecimal("30000"))
                                        .quantity(10)
                                        .lineTotal(new BigDecimal("300000"))
                                        .returnEligibleUntil(LocalDateTime.now().plusDays(25))
                                        .warrantyEligibleUntil(LocalDateTime.now().plusDays(175))
                                        .returnStatus("NONE")
                                        .build();

                        order2.getItems().addAll(List.of(item1, item2, item3));
                        orderItemRepository.saveAll(List.of(item1, item2, item3));

                        paymentTransactionRepository.save(PaymentTransaction.builder()
                                        .order(order2)
                                        .paymentRef("VNPAY-REF-002-"
                                                        + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                                        .gateway(PaymentGateway.VNPAY)
                                        .amount(order2.getTotalAmount())
                                        .gatewayTransactionNo("VNPAY-TRANS-98124401")
                                        .status(PaymentTransactionStatus.SUCCESS)
                                        .rawResponse("{\"vnp_ResponseCode\":\"00\",\"vnp_TransactionStatus\":\"00\"}")
                                        .build());

                        orderMap.put("order2", order2);
                } else {
                        orderRepository.findByOrderCode(code2).ifPresent(o -> orderMap.put("order2", o));
                }

                // Order 3: CONFIRMED (customer, COD, UNPAID, 210,000 đ)
                String code3 = "ECO-ORD-20260910-003";
                if (!orderRepository.existsByOrderCode(code3) && customer != null && pComboPicnic != null) {
                        Order order3 = Order.builder()
                                        .user(customer)
                                        .orderCode(code3)
                                        .status(OrderStatus.CONFIRMED)
                                        .paymentMethod(PaymentMethod.COD)
                                        .paymentStatus(PaymentStatus.UNPAID)
                                        .totalAmount(pComboPicnic.getSellingPrice())
                                        .recipientName("Nguyễn Văn Hùng")
                                        .recipientPhone("0922222222")
                                        .deliveryAddress("45 Hoàng Diệu, Phường 5, Quận Phú Nhuận, TP. Hồ Chí Minh")
                                        .orderedAt(LocalDateTime.now().minusDays(1))
                                        .confirmedAt(LocalDateTime.now().minusHours(12))
                                        .build();

                        order3 = orderRepository.save(order3);

                        OrderItem item1 = OrderItem.builder()
                                        .order(order3)
                                        .product(pComboPicnic)
                                        .productName(pComboPicnic.getName())
                                        .unitPrice(pComboPicnic.getSellingPrice())
                                        .quantity(1)
                                        .lineTotal(pComboPicnic.getSellingPrice())
                                        .returnStatus("NONE")
                                        .build();

                        order3.getItems().add(item1);
                        orderItemRepository.save(item1);
                        orderMap.put("order3", order3);
                } else {
                        orderRepository.findByOrderCode(code3).ifPresent(o -> orderMap.put("order3", o));
                }

                // Order 4: PENDING (thuHa, VNPAY, UNPAID, 154,000 đ)
                String code4 = "ECO-ORD-20260912-004";
                if (!orderRepository.existsByOrderCode(code4) && thuHa != null && pSampleKit != null) {
                        Product pStraw = products.get("Hộp 100 Ống Hút Cỏ Bàng Tự Nhiên 20cm (Phi 6-8mm)");
                        BigDecimal total = pSampleKit.getSellingPrice()
                                        .add(pStraw != null ? pStraw.getSellingPrice() : BigDecimal.ZERO);

                        Order order4 = Order.builder()
                                        .user(thuHa)
                                        .orderCode(code4)
                                        .status(OrderStatus.PENDING)
                                        .paymentMethod(PaymentMethod.VNPAY)
                                        .paymentStatus(PaymentStatus.UNPAID)
                                        .totalAmount(total)
                                        .recipientName("Phạm Thu Hà")
                                        .recipientPhone("0944444444")
                                        .deliveryAddress("215 Cầu Giấy, Phường Dịch Vọng, Quận Cầu Giấy, Hà Nội")
                                        .orderedAt(LocalDateTime.now().minusHours(2))
                                        .build();

                        order4 = orderRepository.save(order4);

                        List<OrderItem> items = new ArrayList<>();
                        items.add(OrderItem.builder()
                                        .order(order4)
                                        .product(pSampleKit)
                                        .productName(pSampleKit.getName())
                                        .unitPrice(pSampleKit.getSellingPrice())
                                        .quantity(1)
                                        .lineTotal(pSampleKit.getSellingPrice())
                                        .returnStatus("NONE")
                                        .build());

                        if (pStraw != null) {
                                items.add(OrderItem.builder()
                                                .order(order4)
                                                .product(pStraw)
                                                .productName(pStraw.getName())
                                                .unitPrice(pStraw.getSellingPrice())
                                                .quantity(1)
                                                .lineTotal(pStraw.getSellingPrice())
                                                .returnStatus("NONE")
                                                .build());
                        }

                        order4.getItems().addAll(items);
                        orderItemRepository.saveAll(items);
                        orderMap.put("order4", order4);
                } else {
                        orderRepository.findByOrderCode(code4).ifPresent(o -> orderMap.put("order4", o));
                }

                // Order 5: CANCELLED (customer, COD, UNPAID, 95,000 đ)
                String code5 = "ECO-ORD-20260908-005";
                if (!orderRepository.existsByOrderCode(code5) && customer != null && pBurger != null) {
                        Order order5 = Order.builder()
                                        .user(customer)
                                        .orderCode(code5)
                                        .status(OrderStatus.CANCELLED)
                                        .paymentMethod(PaymentMethod.COD)
                                        .paymentStatus(PaymentStatus.UNPAID)
                                        .totalAmount(pBurger.getSellingPrice())
                                        .recipientName("Nguyễn Văn Hùng")
                                        .recipientPhone("0922222222")
                                        .deliveryAddress(
                                                        "128 Nguyễn Đình Chiểu, Phường Võ Thị Sáu, Quận 3, TP. Hồ Chí Minh")
                                        .cancellationReason(
                                                        "Khách hàng đổi ý muốn chuyển sang đặt hộp cơm bã mía 2 ngăn.")
                                        .orderedAt(LocalDateTime.now().minusDays(5))
                                        .cancelledAt(LocalDateTime.now().minusDays(4))
                                        .build();

                        order5 = orderRepository.save(order5);

                        OrderItem item1 = OrderItem.builder()
                                        .order(order5)
                                        .product(pBurger)
                                        .productName(pBurger.getName())
                                        .unitPrice(pBurger.getSellingPrice())
                                        .quantity(1)
                                        .lineTotal(pBurger.getSellingPrice())
                                        .returnStatus("NONE")
                                        .build();

                        order5.getItems().add(item1);
                        orderItemRepository.save(item1);
                        orderMap.put("order5", order5);
                } else {
                        orderRepository.findByOrderCode(code5).ifPresent(o -> orderMap.put("order5", o));
                }

                log.info("8. Khởi tạo Đơn hàng mẫu (COMPLETED B2C, COMPLETED B2B, CONFIRMED, PENDING, CANCELLED) hoàn tất.");
                return orderMap;
        }

        // =================================================================================
        // 9. SHIPPING ORDERS & LOGS
        // =================================================================================
        private void seedShippingOrders(Map<String, Order> orders) {
                Order order1 = orders.get("order1");
                if (order1 != null && shippingOrderRepository.findByOrderId(order1.getId()).isEmpty()) {
                        String tracking1 = "ECO-SHIP-20260901-H1A8K";
                        ShippingOrder ship1 = ShippingOrder.builder()
                                        .trackingNumber(tracking1)
                                        .order(order1)
                                        .shippingType(ShippingType.FORWARD)
                                        .carrier(ShippingCarrier.ECO_EXPRESS)
                                        .status(ShippingStatus.DELIVERED)
                                        .senderName("Kho Tổng EcoMartX")
                                        .senderPhone("0281234567")
                                        .senderAddress("12 Đường A, Phường B, Quận C, TP. Hồ Chí Minh")
                                        .receiverName(order1.getRecipientName())
                                        .receiverPhone(order1.getRecipientPhone())
                                        .receiverAddress(order1.getDeliveryAddress())
                                        .shippingFee(new BigDecimal("25000"))
                                        .feeBearer(FeeBearer.SHOP)
                                        .codAmount(BigDecimal.ZERO)
                                        .pickedAt(LocalDateTime.now().minusDays(10))
                                        .deliveredAt(LocalDateTime.now().minusDays(8))
                                        .build();

                        ShippingOrder saved1 = shippingOrderRepository.save(ship1);

                        shippingLogRepository.save(ShippingLog.builder()
                                        .shippingOrder(saved1)
                                        .status(ShippingStatus.READY_TO_PICK)
                                        .location("Kho Tổng EcoMartX, TP.HCM")
                                        .note("Kiện hàng đã được đóng thùng carton sinh thái và dán nhãn vận chuyển.")
                                        .build());

                        shippingLogRepository.save(ShippingLog.builder()
                                        .shippingOrder(saved1)
                                        .status(ShippingStatus.PICKING)
                                        .location("Bưu cục Eco Express Quận 1")
                                        .note("Bưu tá đã lấy hàng thành công từ kho EcoMartX.")
                                        .build());

                        shippingLogRepository.save(ShippingLog.builder()
                                        .shippingOrder(saved1)
                                        .status(ShippingStatus.DELIVERING)
                                        .location("Trung tâm phân phối miền Nam")
                                        .note("Kiện hàng đang được luân chuyển an toàn đến bưu cục phát Quận 3.")
                                        .build());

                        shippingLogRepository.save(ShippingLog.builder()
                                        .shippingOrder(saved1)
                                        .status(ShippingStatus.DELIVERED)
                                        .location(order1.getDeliveryAddress())
                                        .note("Giao hàng thành công cho anh Nguyễn Văn Hùng.")
                                        .build());
                }

                Order order2 = orders.get("order2");
                if (order2 != null && shippingOrderRepository.findByOrderId(order2.getId()).isEmpty()) {
                        String tracking2 = "ECO-SHIP-20260905-B2B9X";
                        ShippingOrder ship2 = ShippingOrder.builder()
                                        .trackingNumber(tracking2)
                                        .order(order2)
                                        .shippingType(ShippingType.FORWARD)
                                        .carrier(ShippingCarrier.ECO_EXPRESS)
                                        .status(ShippingStatus.DELIVERED)
                                        .senderName("Kho Tổng EcoMartX")
                                        .senderPhone("0281234567")
                                        .senderAddress("12 Đường A, Phường B, Quận C, TP. Hồ Chí Minh")
                                        .receiverName(order2.getRecipientName())
                                        .receiverPhone(order2.getRecipientPhone())
                                        .receiverAddress(order2.getDeliveryAddress())
                                        .shippingFee(new BigDecimal("120000"))
                                        .feeBearer(FeeBearer.SHOP)
                                        .codAmount(BigDecimal.ZERO)
                                        .pickedAt(LocalDateTime.now().minusDays(6))
                                        .deliveredAt(LocalDateTime.now().minusDays(5))
                                        .build();

                        ShippingOrder saved2 = shippingOrderRepository.save(ship2);

                        shippingLogRepository.save(ShippingLog.builder()
                                        .shippingOrder(saved2)
                                        .status(ShippingStatus.READY_TO_PICK)
                                        .location("Kho Tổng EcoMartX, TP.HCM")
                                        .note("Đã chuẩn bị 3 thùng hàng lớn (2 thùng hộp bã mía + 1 thùng ly giấy), xe tải nhận hàng.")
                                        .build());

                        shippingLogRepository.save(ShippingLog.builder()
                                        .shippingOrder(saved2)
                                        .status(ShippingStatus.DELIVERED)
                                        .location(order2.getDeliveryAddress())
                                        .note("Đã bàn giao đủ số lượng 3 thùng hàng cho quản lý Bếp Xanh Takeaway.")
                                        .build());
                }

                Order order3 = orders.get("order3");
                if (order3 != null && shippingOrderRepository.findByOrderId(order3.getId()).isEmpty()) {
                        String tracking3 = "ECO-SHIP-20260910-C7M2P";
                        ShippingOrder ship3 = ShippingOrder.builder()
                                        .trackingNumber(tracking3)
                                        .order(order3)
                                        .shippingType(ShippingType.FORWARD)
                                        .carrier(ShippingCarrier.ECO_EXPRESS)
                                        .status(ShippingStatus.READY_TO_PICK)
                                        .senderName("Kho Tổng EcoMartX")
                                        .senderPhone("0281234567")
                                        .senderAddress("12 Đường A, Phường B, Quận C, TP. Hồ Chí Minh")
                                        .receiverName(order3.getRecipientName())
                                        .receiverPhone(order3.getRecipientPhone())
                                        .receiverAddress(order3.getDeliveryAddress())
                                        .shippingFee(new BigDecimal("25000"))
                                        .feeBearer(FeeBearer.SHOP)
                                        .codAmount(order3.getTotalAmount())
                                        .estimatedDeliveryAt(LocalDateTime.now().plusDays(2))
                                        .build();

                        ShippingOrder saved3 = shippingOrderRepository.save(ship3);

                        shippingLogRepository.save(ShippingLog.builder()
                                        .shippingOrder(saved3)
                                        .status(ShippingStatus.READY_TO_PICK)
                                        .location("Kho Tổng EcoMartX, TP.HCM")
                                        .note("Đơn hàng đã được tiếp nhận và đóng gói sinh thái, sẵn sàng giao cho bưu tá.")
                                        .build());
                }

                log.info("9. Khởi tạo Vận đơn giao hàng và Nhật ký lộ trình (ShippingOrders & ShippingLogs) hoàn tất.");
        }

        // =================================================================================
        // 10. REVIEWS (Đánh giá thực tế từ khách mua hàng)
        // =================================================================================
        private void seedReviews(Map<String, User> users, Map<String, Order> orders, Map<String, Product> products) {
                Order order1 = orders.get("order1");
                if (order1 == null) {
                        order1 = orderRepository.findByOrderCode("ECO-ORD-20260901-001").orElse(null);
                }
                User customer = users.get("customer");

                if (order1 != null && customer != null) {
                        List<OrderItem> items = orderItemRepository.findByOrderId(order1.getId());
                        if (items.size() >= 2) {
                                OrderItem item1 = items.get(0);
                                if (!reviewRepository.existsByOrderItemId(item1.getId())) {
                                        reviewRepository.save(Review.builder()
                                                        .user(customer)
                                                        .product(item1.getProduct())
                                                        .orderItem(item1)
                                                        .rating(5)
                                                        .comment("Hộp bã mía rất dày dặn và cứng cáp, đựng cơm nóng và canh không hề bị mềm đáy như hộp xốp. Cực kỳ an tâm cho sức khỏe cả nhà!")
                                                        .isVisible(true)
                                                        .build());
                                }

                                OrderItem item2 = items.get(1);
                                if (!reviewRepository.existsByOrderItemId(item2.getId())) {
                                        reviewRepository.save(Review.builder()
                                                        .user(customer)
                                                        .product(item2.getProduct())
                                                        .orderItem(item2)
                                                        .rating(5)
                                                        .comment("Tô bã mía có nắp đậy khít khao, đựng bún phở nóng hổi mang về không rỉ một giọt nước lèo nào. Chất lượng tuyệt vời!")
                                                        .isVisible(true)
                                                        .build());
                                }
                        }
                }

                Order order2 = orders.get("order2");
                if (order2 == null) {
                        order2 = orderRepository.findByOrderCode("ECO-ORD-20260905-002").orElse(null);
                }
                User b2b = users.get("b2bPartner");
                if (order2 != null && b2b != null) {
                        List<OrderItem> b2bItems = orderItemRepository.findByOrderId(order2.getId());
                        if (!b2bItems.isEmpty()) {
                                OrderItem b2bItem = b2bItems.get(0);
                                if (!reviewRepository.existsByOrderItemId(b2bItem.getId())) {
                                        reviewRepository.save(Review.builder()
                                                        .user(b2b)
                                                        .product(b2bItem.getProduct())
                                                        .orderItem(b2bItem)
                                                        .rating(5)
                                                        .comment("Quán mình đã chuyển hẳn sang dùng hộp bã mía EcoMartX cho chuỗi takeaway. Khách hàng khen ngợi rất nhiều, đóng gói thùng lớn cẩn thận, xuất hóa đơn VAT nhanh chóng.")
                                                        .isVisible(true)
                                                        .build());
                                }
                        }
                }

                log.info("10. Khởi tạo Đánh giá sản phẩm đã mua (Reviews) hoàn tất.");
        }

        // =================================================================================
        // 11. RETURN REQUESTS & EVIDENCES
        // =================================================================================
        private void seedReturnRequests(Map<String, User> users, Map<String, Order> orders) {
                Order order1 = orders.get("order1");
                if (order1 == null) {
                        order1 = orderRepository.findByOrderCode("ECO-ORD-20260901-001").orElse(null);
                }
                User customer = users.get("customer");

                String reqCode = "RET-20260906-001";
                if (order1 != null && customer != null
                                && returnRequestRepository.findByRequestCode(reqCode).isEmpty()) {
                        List<OrderItem> items = orderItemRepository.findByOrderId(order1.getId());
                        if (!items.isEmpty()) {
                                OrderItem firstItem = items.get(0);

                                ReturnRequest req = ReturnRequest.builder()
                                                .requestCode(reqCode)
                                                .user(customer)
                                                .order(order1)
                                                .requestType(ReturnRequestType.RETURN_REFUND)
                                                .status(ReturnRequestStatus.COMPLETED)
                                                .reason("Sản phẩm bị hư hỏng, bể vỡ trong quá trình vận chuyển")
                                                .customerNote("Kiện hàng bị cấn dập góc thùng dẫn đến 1 cọc hộp bã mía bị nứt mép viền, nhờ shop hoàn tiền giúp.")
                                                .refundAmount(firstItem.getUnitPrice())
                                                .pickupAddress(order1.getDeliveryAddress())
                                                .pickupContactName(order1.getRecipientName())
                                                .pickupContactPhone(order1.getRecipientPhone())
                                                .adminNote("Đã xác nhận biên bản đồng kiểm với bên vận chuyển Eco Express. Đồng ý hoàn tiền cho khách.")
                                                .qcPassed(true)
                                                .qcNotes("Sản phẩm bị dập gãy góc do va đập ngoại lực khi vận chuyển, xác nhận đạt điều kiện bảo hành hoàn tiền.")
                                                .approvedAt(LocalDateTime.now().minusDays(5))
                                                .completedAt(LocalDateTime.now().minusDays(4))
                                                .build();

                                ReturnRequest savedReq = returnRequestRepository.save(req);

                                returnRequestItemRepository.save(ReturnRequestItem.builder()
                                                .returnRequest(savedReq)
                                                .orderItem(firstItem)
                                                .product(firstItem.getProduct())
                                                .productName(firstItem.getProductName())
                                                .quantity(1)
                                                .unitPrice(firstItem.getUnitPrice())
                                                .build());

                                returnRequestEvidenceRepository.save(ReturnRequestEvidence.builder()
                                                .returnRequest(savedReq)
                                                .mediaUrl("https://images.unsplash.com/photo-1614088685112-0a760b71a3c8?w=600")
                                                .mediaType("IMAGE")
                                                .build());
                        }
                }

                log.info("11. Khởi tạo Yêu cầu đổi trả & Hình ảnh bằng chứng (ReturnRequests & Evidences) hoàn tất.");
        }

        // =================================================================================
        // 12. CONTACT MESSAGES (Hộp thư liên hệ B2C & B2B)
        // =================================================================================
        private void seedContactMessages() {
                if (contactMessageRepository.count() == 0) {
                        List<ContactMessage> messages = List.of(
                                        ContactMessage.builder()
                                                        .fullName("Chuỗi Cơm Niêu Sài Gòn (Anh Tuấn)")
                                                        .email("tuan.comnieu@gmail.com")
                                                        .phone("0918889999")
                                                        .subject("Yêu cầu báo giá sỉ 50 thùng hộp bã mía 3 ngăn và khay bã mía hàng tháng")
                                                        .content("Chào EcoMartX, chuỗi nhà hàng chúng tôi có 5 chi nhánh tại TP.HCM, mỗi tháng tiêu thụ khoảng 50 thùng hộp cơm 3 ngăn và 30 thùng tô bã mía 750ml. Vui lòng gửi bảng báo giá sỉ, chiết khấu và hợp đồng nguyên tắc qua email giúp tôi.")
                                                        .status(ContactStatus.NEW)
                                                        .createdAt(LocalDateTime.now().minusHours(3))
                                                        .build(),

                                        ContactMessage.builder()
                                                        .fullName("Tiệm Cà Phê Mộc Xanh (Chị Thảo)")
                                                        .email("thao.mocxanhcafe@gmail.com")
                                                        .phone("0987112233")
                                                        .subject("Xin mẫu dùng thử ly giấy kraft 12oz và ống hút cỏ bàng")
                                                        .content("Quán tôi đang lên kế hoạch loại bỏ 100% đồ nhựa 1 lần. Tôi muốn xin 1 set mẫu thử ly giấy kraft 12oz và ống hút cỏ bàng để test khả năng giữ nhiệt thức uống trước khi đặt số lượng lớn.")
                                                        .status(ContactStatus.NEW)
                                                        .createdAt(LocalDateTime.now().minusDays(1))
                                                        .build(),

                                        ContactMessage.builder()
                                                        .fullName("Nguyễn Lan Anh")
                                                        .email("lananh.events@gmail.com")
                                                        .phone("0908556677")
                                                        .subject("Tư vấn combo tiệc ngoài trời cho 30 người")
                                                        .content("Công ty tôi tổ chức dã ngoại cuối tuần tại Cần Giờ cho 30 nhân viên. EcoMartX có combo sẵn đầy đủ hộp, đĩa, ly, dao muỗng nĩa gỗ không? Nhờ shop gọi tư vấn.")
                                                        .status(ContactStatus.RESOLVED)
                                                        .createdAt(LocalDateTime.now().minusDays(3))
                                                        .resolvedAt(LocalDateTime.now().minusDays(2))
                                                        .build(),

                                        ContactMessage.builder()
                                                        .fullName("Nhà Hàng Chay An Nhiên (Quản lý)")
                                                        .email("annhien.vegan@gmail.com")
                                                        .phone("0934112233")
                                                        .subject("Phản hồi chất lượng tô bã mía 750ml giao đợt 1")
                                                        .content("Đã nhận đủ 10 thùng tô bã mía 750ml trong sáng nay. Hàng đóng gói rất kỹ, bọc màng sạch sẽ, nắp đậy khít giao bún chay không bị đổ. Cảm ơn đội ngũ EcoMartX!")
                                                        .status(ContactStatus.RESOLVED)
                                                        .createdAt(LocalDateTime.now().minusDays(5))
                                                        .resolvedAt(LocalDateTime.now().minusDays(4))
                                                        .build());

                        contactMessageRepository.saveAll(messages);
                }
                log.info("12. Khởi tạo Hộp thư liên hệ (ContactMessages) hoàn tất (4 tin nhắn thực tế).");
        }
}
