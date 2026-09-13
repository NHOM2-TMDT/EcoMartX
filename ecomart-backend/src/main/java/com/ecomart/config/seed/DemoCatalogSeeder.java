package com.ecomart.config.seed;

import com.ecomart.entity.Brand;
import com.ecomart.entity.Category;
import com.ecomart.entity.Certification;
import com.ecomart.entity.Inventory;
import com.ecomart.entity.Policy;
import com.ecomart.entity.Product;
import com.ecomart.entity.ProductImage;
import com.ecomart.entity.enums.FeeBearer;
import com.ecomart.entity.enums.PolicyType;
import com.ecomart.repository.BrandRepository;
import com.ecomart.repository.CategoryRepository;
import com.ecomart.repository.CertificationRepository;
import com.ecomart.repository.InventoryRepository;
import com.ecomart.repository.PolicyRepository;
import com.ecomart.repository.ProductImageRepository;
import com.ecomart.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.ecomart.config.seed.DemoSeedSupport.COSMETIC_CATEGORY_NAME;
import static com.ecomart.config.seed.DemoSeedSupport.OUT_OF_STOCK_PRODUCT_NAME;
import static com.ecomart.config.seed.DemoSeedSupport.PREMIUM_WARRANTY_PRODUCT_NAME;
import static com.ecomart.config.seed.DemoSeedSupport.COSMETIC_RETURN_DAYS;
import static com.ecomart.config.seed.DemoSeedSupport.PREMIUM_WARRANTY_DAYS;

/**
 * Seeder domain CATALOG: chứng nhận xanh, danh mục, thương hiệu, sản phẩm (kèm ảnh + tồn kho)
 * và policy 3 tầng (toàn sàn → danh mục → sản phẩm).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DemoCatalogSeeder {

    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final CertificationRepository certificationRepository;
    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final InventoryRepository inventoryRepository;
    private final PolicyRepository policyRepository;
    private final DemoSeedContext context;

    public void seed() {
        if (context.isSkipped()) {
            return;
        }
        seedCertifications();
        seedCategories();
        seedBrands();
        seedProducts();
        seedPolicies();

        log.info("[Demo Seed][Catalog] {} chứng nhận, {} danh mục, {} thương hiệu, {} sản phẩm ({} sản phẩm hết hàng).",
                context.getCertifications().size(), context.getCategories().size(), context.getBrands().size(),
                context.getProducts().size(),
                context.getProducts().size() - context.getSellableProducts().size());
    }

    // ────────────────────────────────────────────────────────────
    //  Định nghĩa sản phẩm demo
    // ────────────────────────────────────────────────────────────

    private record ProductSpec(
            String name,
            String description,
            BigDecimal price,
            BigDecimal originalPrice,
            int ecoScore,
            String material,
            String category,
            String brand,
            List<String> certifications,
            List<String> imageUrls,
            int stockQuantity
    ) {
    }

    private List<ProductSpec> productSpecs() {
        return List.of(
                new ProductSpec(
                        "Bình Giữ Nhiệt Vỏ Tre Tự Nhiên EcoBottle 500ml",
                        "Bình giữ nhiệt chất liệu inox 304 bên trong kết hợp vỏ tre tự nhiên gia công tỉ mỉ bên ngoài. "
                                + "Giữ nhiệt nóng 8 giờ và lạnh 12 giờ, nắp chống rò rỉ, phù hợp mang theo đi học, đi làm.",
                        new BigDecimal("280000"), new BigDecimal("350000"), 5,
                        "Tre tự nhiên rừng trồng + Ruột inox 304 cao cấp",
                        "Gia Dụng Xanh", "EcoLiving Vietnam",
                        List.of("FSC Certified"),
                        List.of(
                                "https://images.unsplash.com/photo-1602143407151-7111542de6e8?auto=format&fit=crop&q=80&w=600",
                                "https://images.unsplash.com/photo-1544816155-12df9643f363?auto=format&fit=crop&q=80&w=600"),
                        42),
                new ProductSpec(
                        "Bộ 4 Bàn Chải Đánh Răng Tre Kháng Khuẩn Zero-Waste",
                        "Cán bàn chải 100% bằng tre tự nhiên phân hủy sinh học, lông bàn chải than hoạt tính kháng khuẩn "
                                + "mềm mại bảo vệ nướu. Bộ 4 cây dùng cho cả gia đình trong 1 năm.",
                        new BigDecimal("75000"), new BigDecimal("95000"), 5,
                        "Thân tre tự nhiên + Sợi than tre hoạt tính",
                        "Chăm Sóc Cá Nhân Zero-Waste", "Bamboo Life",
                        List.of("FSC Certified", "Cruelty-Free & Vegan"),
                        List.of(
                                "https://images.unsplash.com/photo-1593030761757-71fae45fa0e7?auto=format&fit=crop&q=80&w=600",
                                "https://images.unsplash.com/photo-1589365278144-c9e705f843ba?auto=format&fit=crop&q=80&w=600"),
                        96),
                new ProductSpec(
                        "Túi Tote Canvas Sợi Đay Tự Nhiên GreenLife",
                        "Túi vải tote đựng đồ dạo phố và đi chợ thay thế túi nilon, đường may chắc chắn, "
                                + "chịu lực lên đến 15kg, có ngăn trong đựng điện thoại.",
                        new BigDecimal("145000"), new BigDecimal("180000"), 4,
                        "Sợi đay hữu cơ kết hợp vải canvas mộc tự nhiên",
                        "Thời Trang Bền Vững", "Green Earth Co.",
                        List.of("Global Recycled Standard (GRS)", "Fair Trade Certified"),
                        List.of(
                                "https://images.unsplash.com/photo-1544816155-12df9643f363?auto=format&fit=crop&q=80&w=600",
                                "https://images.unsplash.com/photo-1597484661643-2f5fef640dd1?auto=format&fit=crop&q=80&w=600"),
                        58),
                new ProductSpec(
                        "Xà Phòng Dầu Dừa & Than Tre Hữu Cơ Cocoon 100g",
                        "Xà phòng thảo mộc làm sạch sâu lỗ chân lông, dưỡng ẩm tự nhiên, không chứa hạt vi nhựa, "
                                + "paraben hay sulfate. An toàn cho da nhạy cảm và da dầu mụn.",
                        new BigDecimal("68000"), new BigDecimal("85000"), 5,
                        "Dầu dừa Bến Tre ép lạnh + Than tre hoạt tính",
                        COSMETIC_CATEGORY_NAME, "Cocoon Vegan",
                        List.of("Cruelty-Free & Vegan", "USDA Organic"),
                        List.of(
                                "https://images.unsplash.com/photo-1607006314143-6c84c1f6d3f2?auto=format&fit=crop&q=80&w=600",
                                "https://images.unsplash.com/photo-1600857544200-b2f666a9a2ec?auto=format&fit=crop&q=80&w=600"),
                        74),
                new ProductSpec(
                        "Set 50 Hộp Cơm Bã Mía Tự Phân Hủy Sinh Học 600ml",
                        "Hộp đựng thức ăn chịu nhiệt tốt, dùng được trong lò vi sóng, phân hủy hoàn toàn trong đất "
                                + "sau 45-60 ngày. Phù hợp quán ăn mang về và sự kiện xanh.",
                        new BigDecimal("125000"), new BigDecimal("150000"), 5,
                        "100% bã mía tự nhiên không chất tẩy trắng",
                        "Gia Dụng Xanh", "EcoLiving Vietnam",
                        List.of("FSC Certified"),
                        List.of("https://images.unsplash.com/photo-1614088685112-0a760b71a3c8?auto=format&fit=crop&q=80&w=600"),
                        120),
                new ProductSpec(
                        "Hộp 100 Ống Hút Cỏ Bàng Tự Nhiên Sấy Khô 20cm",
                        "Ống hút làm thủ công từ cỏ bàng tự nhiên vùng Đồng Tháp Mười, không ngâm hóa chất, "
                                + "dùng được cho cả nước nóng và lạnh, phân hủy sinh học hoàn toàn.",
                        new BigDecimal("55000"), new BigDecimal("70000"), 5,
                        "Cỏ bàng tự nhiên sấy khô tiệt trùng UV",
                        "Gia Dụng Xanh", "Green Earth Co.",
                        List.of("USDA Organic"),
                        List.of("https://images.unsplash.com/photo-1591195853828-11db59a44f6b?auto=format&fit=crop&q=80&w=600"),
                        31),
                new ProductSpec(
                        "Áo Thun Cotton Hữu Cơ Unisex Tái Chế EcoTee",
                        "Áo thun phong cách basic dệt từ sợi cotton hữu cơ tái chế, mềm mại, thoáng mát và thân thiện "
                                + "với làn da. Form unisex dễ phối đồ, có size S đến XXL.",
                        new BigDecimal("220000"), new BigDecimal("290000"), 4,
                        "100% Organic Cotton đạt chuẩn dệt may quốc tế",
                        "Thời Trang Bền Vững", "Green Earth Co.",
                        List.of("OEKO-TEX Standard 100", "Global Recycled Standard (GRS)"),
                        List.of("https://images.unsplash.com/photo-1521572267360-ee0c2909d518?auto=format&fit=crop&q=80&w=600"),
                        64),
                new ProductSpec(
                        "Nước Giặt Sinh Học Lên Men Từ Dứa EcoClean 2L",
                        "Nước giặt enzyme lên men từ vỏ dứa tự nhiên, an toàn cho trẻ nhỏ và người có làn da nhạy cảm, "
                                + "nước thải phân hủy sinh học không gây hại nguồn nước.",
                        new BigDecimal("165000"), new BigDecimal("195000"), 5,
                        "Enzyme dứa lên men tự nhiên + Tinh dầu tràm trà",
                        "Gia Dụng Xanh", "EcoLiving Vietnam",
                        List.of("Cruelty-Free & Vegan"),
                        List.of("https://images.unsplash.com/photo-1585421514738-01798e348b17?auto=format&fit=crop&q=80&w=600"),
                        88),
                new ProductSpec(
                        "Ly Gốm Sứ Thủ Công Mộc Men Tro Tràng An 350ml",
                        "Ly uống nước gốm sứ mộc nung củi nhiệt độ cao, men tro tự nhiên không chì, "
                                + "lưu giữ phong vị đồ uống trọn vẹn. Mỗi sản phẩm là một phiên bản men độc bản.",
                        new BigDecimal("95000"), new BigDecimal("120000"), 4,
                        "Đất sét tự nhiên + Men tro nung nhiệt độ cao 1250°C",
                        "Gia Dụng Xanh", "Bamboo Life",
                        List.of("Fair Trade Certified"),
                        List.of("https://images.unsplash.com/photo-1514432324607-a09d9b4aefdd?auto=format&fit=crop&q=80&w=600"),
                        26),
                new ProductSpec(
                        "Hạt Điều Hữu Cơ Rang Củi Bình Phước Annam 250g",
                        "Hạt điều chuẩn USDA Organic thu hoạch từ vườn điều sinh thái Bình Phước, rang củi giữ trọn "
                                + "vị ngọt bùi tự nhiên, không tẩm muối hay chất bảo quản.",
                        new BigDecimal("135000"), new BigDecimal("160000"), 5,
                        "100% hạt điều hữu cơ Bình Phước loại 1",
                        "Thực Phẩm Hữu Cơ", "Annam Organic",
                        List.of("USDA Organic", "Fair Trade Certified"),
                        List.of("https://images.unsplash.com/photo-1509440159596-0249088772ff?auto=format&fit=crop&q=80&w=600"),
                        3),
                new ProductSpec(
                        PREMIUM_WARRANTY_PRODUCT_NAME,
                        "Đèn bàn tre dùng pin sạc USB-C, nhiệt độ màu ánh sáng ấm 3000K chống mỏi mắt khi đọc sách, "
                                + "ba mức độ sáng và hẹn giờ tự tắt. Bảo hành chính hãng 12 tháng.",
                        new BigDecimal("420000"), new BigDecimal("520000"), 4,
                        "Thân tre nứa tự nhiên + Đèn LED tiết kiệm điện",
                        "Gia Dụng Xanh", "Bamboo Life",
                        List.of("FSC Certified", "Fair Trade Certified"),
                        List.of("https://images.unsplash.com/photo-1507473885765-e6ed057f782c?auto=format&fit=crop&q=80&w=600"),
                        5),
                new ProductSpec(
                        OUT_OF_STOCK_PRODUCT_NAME,
                        "Nến thơm làm từ sáp đậu nành tự nhiên, tinh dầu bạc hà the mát, bấc cotton không chì. "
                                + "Thời gian cháy khoảng 35 giờ, hũ thủy tinh tái sử dụng được.",
                        new BigDecimal("185000"), new BigDecimal("230000"), 5,
                        "Sáp đậu nành + Tinh dầu bạc hà nguyên chất + Bấc cotton",
                        "Chăm Sóc Cá Nhân Zero-Waste", "Cocoon Vegan",
                        List.of("Cruelty-Free & Vegan", "USDA Organic"),
                        List.of("https://images.unsplash.com/photo-1602874801006-e26c4c5b5e8a?auto=format&fit=crop&q=80&w=600"),
                        0)
        );
    }

    // ────────────────────────────────────────────────────────────
    //  Seed
    // ────────────────────────────────────────────────────────────

    private void seedCertifications() {
        List<Certification> certifications = List.of(
                Certification.builder()
                        .name("FSC Certified")
                        .description("Chứng nhận quản lý rừng và gỗ bền vững theo tiêu chuẩn quốc tế")
                        .iconUrl("https://images.unsplash.com/photo-1542601906990-b4d3fb778b09?w=100")
                        .isActive(true).build(),
                Certification.builder()
                        .name("USDA Organic")
                        .description("Chứng nhận nông nghiệp hữu cơ tiêu chuẩn của Bộ Nông nghiệp Hoa Kỳ")
                        .iconUrl("https://images.unsplash.com/photo-1615485290382-441e4d049cb5?w=100")
                        .isActive(true).build(),
                Certification.builder()
                        .name("Global Recycled Standard (GRS)")
                        .description("Tiêu chuẩn toàn cầu về tỷ lệ thành phần vật liệu tái chế")
                        .iconUrl("https://images.unsplash.com/photo-1532996122724-e3c354a0b15b?w=100")
                        .isActive(true).build(),
                Certification.builder()
                        .name("Fair Trade Certified")
                        .description("Chứng nhận thương mại công bằng và phát triển cộng đồng bền vững")
                        .iconUrl("https://images.unsplash.com/photo-1544717305-2782549b5136?w=100")
                        .isActive(true).build(),
                Certification.builder()
                        .name("OEKO-TEX Standard 100")
                        .description("Đảm bảo an toàn dệt may không chứa chất độc hại cho sức khỏe")
                        .iconUrl("https://images.unsplash.com/photo-1581091226825-a6a2a5aee158?w=100")
                        .isActive(true).build(),
                Certification.builder()
                        .name("Cruelty-Free & Vegan")
                        .description("100% thuần chay, cam kết không thử nghiệm trên động vật")
                        .iconUrl("https://images.unsplash.com/photo-1556228720-195a672e8a03?w=100")
                        .isActive(true).build()
        );

        for (Certification certification : certifications) {
            Certification saved = certificationRepository.findByName(certification.getName())
                    .orElseGet(() -> certificationRepository.save(certification));
            context.getCertifications().put(saved.getName(), saved);
        }
    }

    private void seedCategories() {
        List<Category> categories = List.of(
                Category.builder()
                        .name("Gia Dụng Xanh")
                        .description("Đồ dùng nhà bếp, bình nước, hộp cơm sinh học từ vật liệu tự nhiên")
                        .isActive(true).build(),
                Category.builder()
                        .name("Thời Trang Bền Vững")
                        .description("Quần áo, túi xách từ sợi đay, sợi bông hữu cơ và vải tái chế")
                        .isActive(true).build(),
                Category.builder()
                        .name(COSMETIC_CATEGORY_NAME)
                        .description("Sản phẩm chăm sóc da và cơ thể từ thực vật, an toàn tuyệt đối")
                        .isActive(true).build(),
                Category.builder()
                        .name("Thực Phẩm Hữu Cơ")
                        .description("Nông sản sạch, hạt dinh dưỡng, gia vị đạt tiêu chuẩn USDA Organic")
                        .isActive(true).build(),
                Category.builder()
                        .name("Chăm Sóc Cá Nhân Zero-Waste")
                        .description("Bàn chải tre, xà phòng thiên nhiên, giảm thiểu rác thải nhựa")
                        .isActive(true).build(),
                Category.builder()
                        .name("Sản Phẩm Đang Thử Nghiệm")
                        .description("Danh mục tạm ẩn để kiểm thử luồng ẩn/hiện danh mục của Manager")
                        .isActive(false).build()
        );

        for (Category category : categories) {
            Category saved = categoryRepository.findByName(category.getName())
                    .orElseGet(() -> categoryRepository.save(category));
            context.getCategories().put(saved.getName(), saved);
        }
    }

    private void seedBrands() {
        List<Brand> brands = List.of(
                Brand.builder()
                        .name("EcoLiving Vietnam")
                        .description("Tiên phong giải pháp tiêu dùng xanh và tái sinh vật liệu tại Việt Nam")
                        .isActive(true).build(),
                Brand.builder()
                        .name("Bamboo Life")
                        .description("Chuyên sản xuất sản phẩm gia dụng và cá nhân từ tre tự nhiên")
                        .isActive(true).build(),
                Brand.builder()
                        .name("Cocoon Vegan")
                        .description("Mỹ phẩm 100% thuần chay thuần khiết từ nông sản bản địa Việt Nam")
                        .isActive(true).build(),
                Brand.builder()
                        .name("Green Earth Co.")
                        .description("Thời trang và bao bì sinh học tự phân hủy thân thiện môi trường")
                        .isActive(true).build(),
                Brand.builder()
                        .name("Annam Organic")
                        .description("Nông sản hữu cơ và thực phẩm sạch từ nông trại sinh thái")
                        .isActive(true).build(),
                Brand.builder()
                        .name("EcoTest Lab")
                        .description("Thương hiệu tạm ẩn dùng để kiểm thử luồng khóa/mở thương hiệu")
                        .isActive(false).build()
        );

        for (Brand brand : brands) {
            Brand saved = brandRepository.findByName(brand.getName())
                    .orElseGet(() -> brandRepository.save(brand));
            context.getBrands().put(saved.getName(), saved);
        }
    }

    private void seedProducts() {
        Map<String, Product> existing = new HashMap<>();
        for (Product product : productRepository.findAll()) {
            existing.put(product.getName(), product);
        }

        for (ProductSpec spec : productSpecs()) {
            Product product = existing.get(spec.name());
            if (product == null) {
                Set<Certification> certs = new LinkedHashSet<>();
                for (String certName : spec.certifications()) {
                    Certification certification = context.getCertifications().get(certName);
                    if (certification != null) {
                        certs.add(certification);
                    }
                }

                product = productRepository.save(Product.builder()
                        .name(spec.name())
                        .description(spec.description())
                        .sellingPrice(spec.price())
                        .originalPrice(spec.originalPrice())
                        .ecoScore(spec.ecoScore())
                        .materialInfo(spec.material())
                        .category(context.getCategories().get(spec.category()))
                        .brand(context.getBrands().get(spec.brand()))
                        .certifications(certs)
                        .isVisible(true)
                        .build());

                int displayOrder = 1;
                for (String imageUrl : spec.imageUrls()) {
                    productImageRepository.save(ProductImage.builder()
                            .product(product)
                            .imageUrl(imageUrl)
                            .isPrimary(displayOrder == 1)
                            .displayOrder(displayOrder++)
                            .build());
                }

                inventoryRepository.save(Inventory.builder()
                        .product(product)
                        .quantity(spec.stockQuantity())
                        .build());
            }
            context.getProducts().add(product);
        }

        for (Product product : context.getProducts()) {
            if (!OUT_OF_STOCK_PRODUCT_NAME.equals(product.getName())) {
                context.getSellableProducts().add(product);
            }
        }
        if (context.getSellableProducts().isEmpty()) {
            context.getSellableProducts().addAll(context.getProducts());
        }
    }

    /** Policy 3 tầng: global (DataInitializer) → danh mục → sản phẩm để luồng resolvePolicy thể hiện đủ. */
    private void seedPolicies() {
        Category cosmetic = context.getCategories().get(COSMETIC_CATEGORY_NAME);
        if (cosmetic != null
                && policyRepository.findFirstByCategoryIdAndPolicyTypeAndIsActiveTrue(cosmetic.getId(), PolicyType.RETURN).isEmpty()) {
            policyRepository.save(Policy.builder()
                    .name("Đổi trả Mỹ phẩm trong 3 ngày")
                    .policyType(PolicyType.RETURN)
                    .durationDays(COSMETIC_RETURN_DAYS)
                    .category(cosmetic)
                    .shippingFeeBearer(FeeBearer.SHOP)
                    .conditionsDescription("Mỹ phẩm chỉ được đổi trả trong 3 ngày khi còn nguyên seal, "
                            + "chưa qua sử dụng và có hoá đơn mua hàng.")
                    .isActive(true)
                    .build());
        }

        Product premium = context.getProducts().stream()
                .filter(p -> PREMIUM_WARRANTY_PRODUCT_NAME.equals(p.getName()))
                .findFirst()
                .orElse(null);
        if (premium != null
                && policyRepository.findFirstByProductIdAndPolicyTypeAndIsActiveTrue(premium.getId(), PolicyType.WARRANTY).isEmpty()) {
            policyRepository.save(Policy.builder()
                    .name("Bảo hành 12 tháng cho đèn bàn tre cao cấp")
                    .policyType(PolicyType.WARRANTY)
                    .durationDays(PREMIUM_WARRANTY_DAYS)
                    .product(premium)
                    .shippingFeeBearer(FeeBearer.SPLIT_50_50)
                    .conditionsDescription("Bảo hành 12 tháng cho lỗi bo mạch sạc và đèn LED. "
                            + "Phí vận chuyển bảo hành chia đôi giữa shop và khách hàng.")
                    .isActive(true)
                    .build());
        }
    }
}
