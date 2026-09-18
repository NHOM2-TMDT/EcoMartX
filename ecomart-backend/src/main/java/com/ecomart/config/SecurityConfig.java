package com.ecomart.config;

import com.ecomart.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final CorsConfigurationSource corsConfigurationSource;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Auth endpoints
                        .requestMatchers(HttpMethod.GET, "/api/v1/auth/me").authenticated()
                        .requestMatchers("/api/v1/auth/**").permitAll()

                        // Public Endpoints
                        .requestMatchers(HttpMethod.GET, "/api/v1/products/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/categories/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/brands/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/certifications/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/policies/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/shipping/track/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/files/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/files/upload").authenticated()

                        // Contact, Content Pages & Store Settings Public Endpoints
                        .requestMatchers(HttpMethod.POST, "/api/v1/contact-messages").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/pages/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/settings").permitAll()

                        // Payment Callback Endpoints (VNPay IPN, VNPay Return, SePay Webhook)
                        .requestMatchers("/api/v1/payments/**").permitAll()

                        // Swagger UI & OpenAPI Docs
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()

                        // Admin Only Endpoints (User Management, Sensitive System & Payment Settings)
                        .requestMatchers(
                                "/api/v1/admin/users", "/api/v1/admin/users/**",
                                "/api/v1/admin/settings", "/api/v1/admin/settings/**"
                        ).hasRole("ADMIN")

                        // Shared Support & Content Endpoints (Accessible by both ADMIN and MANAGER)
                        .requestMatchers(
                                "/api/v1/admin/contact-messages", "/api/v1/admin/contact-messages/**",
                                "/api/v1/admin/pages", "/api/v1/admin/pages/**"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        // Operations & Reports Endpoints (Accessible by both ADMIN and MANAGER)
                        .requestMatchers(
                                "/api/v1/admin/products", "/api/v1/admin/products/**",
                                "/api/v1/admin/categories", "/api/v1/admin/categories/**",
                                "/api/v1/admin/brands", "/api/v1/admin/brands/**",
                                "/api/v1/admin/certifications", "/api/v1/admin/certifications/**",
                                "/api/v1/admin/inventory", "/api/v1/admin/inventory/**",
                                "/api/v1/admin/orders", "/api/v1/admin/orders/**",
                                "/api/v1/admin/reviews", "/api/v1/admin/reviews/**",
                                "/api/v1/admin/reports", "/api/v1/admin/reports/**",
                                "/api/v1/admin/returns", "/api/v1/admin/returns/**",
                                "/api/v1/admin/shipping", "/api/v1/admin/shipping/**",
                                "/api/v1/admin/policies", "/api/v1/admin/policies/**"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        // Default Admin Endpoints
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")

                        // Customer / Authenticated Endpoints
                        .requestMatchers("/api/v1/me/**", "/api/v1/orders/**", "/api/v1/returns/**", "/api/v1/shipping/**").authenticated()

                        // Any other request must be authenticated
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
