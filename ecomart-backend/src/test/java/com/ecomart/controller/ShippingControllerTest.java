package com.ecomart.controller;

import com.ecomart.dto.response.ShippingQuoteResponse;
import com.ecomart.entity.enums.ShippingProvider;
import com.ecomart.security.JwtAuthenticationFilter;
import com.ecomart.security.JwtTokenProvider;
import com.ecomart.security.UserPrincipal;
import com.ecomart.service.ShippingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ShippingController.class)
@AutoConfigureMockMvc(addFilters = false)
class ShippingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ShippingService shippingService;

    @MockBean
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private UserPrincipal customerPrincipal;
    private UsernamePasswordAuthenticationToken authToken;

    @BeforeEach
    void setUp() {
        customerPrincipal = UserPrincipal.create(1L, "customer@example.com", "pass", "CUSTOMER", true);
        authToken = new UsernamePasswordAuthenticationToken(customerPrincipal, null, customerPrincipal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authToken);
    }

    @Test
    @DisplayName("GET /api/v1/shipping/quote - quote phí giao hàng trả về HTTP 200")
    void quote_Returns200() throws Exception {
        ShippingQuoteResponse quote = ShippingQuoteResponse.builder()
                .provider(ShippingProvider.MOCK)
                .shippingFee(BigDecimal.ZERO)
                .estimatedDeliveryAt(LocalDateTime.now().plusDays(3))
                .build();

        when(shippingService.quoteForUser(1L, 10L)).thenReturn(quote);

        mockMvc.perform(get("/api/v1/shipping/quote")
                        .param("addressId", "10")
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.provider").value("MOCK"))
                .andExpect(jsonPath("$.data.shippingFee").value(0));
    }
}