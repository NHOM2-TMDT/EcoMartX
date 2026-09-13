package com.ecomart.config.seed;

import com.ecomart.config.seed.DemoSeedSupport.DemoAddress;
import com.ecomart.config.seed.DemoSeedSupport.DemoPerson;
import com.ecomart.entity.Address;
import com.ecomart.entity.Cart;
import com.ecomart.entity.CartItem;
import com.ecomart.entity.Product;
import com.ecomart.entity.Role;
import com.ecomart.entity.User;
import com.ecomart.entity.enums.AuthProvider;
import com.ecomart.entity.enums.RoleName;
import com.ecomart.repository.AddressRepository;
import com.ecomart.repository.CartItemRepository;
import com.ecomart.repository.CartRepository;
import com.ecomart.repository.RoleRepository;
import com.ecomart.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static com.ecomart.config.seed.DemoSeedSupport.DEMO_CUSTOMER_PASSWORD;
import static com.ecomart.config.seed.DemoSeedSupport.MAIN_CUSTOMER_EMAIL;
import static com.ecomart.config.seed.DemoSeedSupport.MAIN_CUSTOMER_JOINED;

/**
 * Seeder domain KHÁCH HÀNG: 15 tài khoản demo (kèm tài khoản chính sẵn có), địa chỉ giao hàng
 * và giỏ hàng để trình diễn luồng mua sắm ngay khi mở app.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DemoCustomerSeeder {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AddressRepository addressRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final DemoSeedSupport support;
    private final DemoSeedContext context;

    public void seed() {
        if (context.isSkipped()) {
            return;
        }

        List<User> customers = seedCustomers();
        context.getCustomers().addAll(customers);
        context.getDefaultAddresses().putAll(seedAddresses(customers));
        seedCarts(customers);

        log.info("[Demo Seed][Customer] {} khách hàng, {} địa chỉ, {} giỏ hàng (mật khẩu khách demo: {}).",
                customers.size(), addressRepository.count(), cartRepository.count(), DEMO_CUSTOMER_PASSWORD);
    }

    private List<User> seedCustomers() {
        Random rnd = support.newRandom();
        Role customerRole = roleRepository.findByName(RoleName.CUSTOMER.name())
                .orElseThrow(() -> new IllegalStateException("Thiếu role CUSTOMER — DataInitializer phải chạy trước."));

        List<User> customers = new ArrayList<>();

        // Tài khoản khách hàng chính do DataSeeder tạo — gắn đơn hàng, địa chỉ, giỏ hàng để demo.
        userRepository.findByEmail(MAIN_CUSTOMER_EMAIL).ifPresent(main -> {
            support.backdate("users", "created_at", main.getId(), MAIN_CUSTOMER_JOINED.atTime(9, 30));
            main.setCreatedAt(MAIN_CUSTOMER_JOINED.atTime(9, 30));
            customers.add(main);
        });

        for (DemoPerson person : support.people()) {
            User user = userRepository.findByEmail(person.email()).orElse(null);
            if (user == null) {
                user = userRepository.saveAndFlush(User.builder()
                        .fullName(person.fullName())
                        .email(person.email())
                        .passwordHash(passwordEncoder.encode(DEMO_CUSTOMER_PASSWORD))
                        .phoneNumber(person.phone())
                        .isActive(person.active())
                        .isEmailVerified(person.emailVerified())
                        .role(customerRole)
                        .authProvider(person.provider())
                        .providerId(person.provider() == AuthProvider.LOCAL
                                ? null
                                : "demo-" + person.email().substring(0, person.email().indexOf('@')))
                        .avatarUrl(person.avatarUrl())
                        .build());
            }

            LocalDateTime joinedAt = person.joinedOn().atTime(9 + rnd.nextInt(8), rnd.nextInt(60));
            support.backdate("users", "created_at", user.getId(), joinedAt);
            user.setCreatedAt(joinedAt);
            customers.add(user);
        }
        return customers;
    }

    private Map<Long, Address> seedAddresses(List<User> customers) {
        Random rnd = support.newRandom();
        List<DemoAddress> pool = support.addressPool();
        Map<Long, Address> defaultAddresses = new LinkedHashMap<>();
        int poolIndex = 0;

        for (User user : customers) {
            Address existing = addressRepository.findByUserIdAndIsDefaultTrue(user.getId()).orElse(null);
            if (existing != null) {
                defaultAddresses.put(user.getId(), existing);
                continue;
            }

            boolean isMainAccount = MAIN_CUSTOMER_EMAIL.equals(user.getEmail());
            int addressCount = isMainAccount ? 2 : (rnd.nextInt(10) < 3 ? 2 : 1);

            for (int i = 0; i < addressCount; i++) {
                DemoAddress address = pool.get(poolIndex++ % pool.size());
                Address saved = addressRepository.saveAndFlush(Address.builder()
                        .user(user)
                        .recipientName(user.getFullName())
                        .recipientPhone(user.getPhoneNumber())
                        .addressDetail(address.detail())
                        .ward(address.ward())
                        .district(address.district())
                        .province(address.province())
                        .isDefault(i == 0)
                        .build());

                LocalDateTime createdAt = user.getCreatedAt() != null
                        ? user.getCreatedAt().plusDays(1)
                        : LocalDateTime.now().minusDays(30);
                support.backdate("addresses", "created_at", saved.getId(), createdAt);
                saved.setCreatedAt(createdAt);

                if (i == 0) {
                    defaultAddresses.put(user.getId(), saved);
                }
            }
        }
        return defaultAddresses;
    }

    private void seedCarts(List<User> customers) {
        Random rnd = support.newRandom();
        if (cartRepository.count() > 0) {
            return;
        }

        List<User> cartOwners = new ArrayList<>();
        customers.stream()
                .filter(u -> MAIN_CUSTOMER_EMAIL.equals(u.getEmail()))
                .findFirst()
                .ifPresent(cartOwners::add);
        for (User candidate : customers) {
            if (cartOwners.size() >= 3) {
                break;
            }
            if (!cartOwners.contains(candidate) && candidate.isActive()) {
                cartOwners.add(candidate);
            }
        }

        List<Product> products = context.getProducts();
        int[][] productIndexes = {{0, 3, 5}, {1, 2}, {4}};
        for (int i = 0; i < cartOwners.size() && i < productIndexes.length; i++) {
            Cart cart = cartRepository.save(Cart.builder().user(cartOwners.get(i)).build());
            for (int productIndex : productIndexes[i]) {
                if (productIndex >= products.size()) {
                    continue;
                }
                cartItemRepository.save(CartItem.builder()
                        .cart(cart)
                        .product(products.get(productIndex))
                        .quantity(1 + rnd.nextInt(3))
                        .build());
            }
        }
    }
}
