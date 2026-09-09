package com.ecomart.controller;

import com.ecomart.dto.response.ShipmentResponse;
import com.ecomart.entity.enums.ShipmentStatus;
import com.ecomart.entity.enums.ShipmentType;
import com.ecomart.entity.enums.ShippingProvider;
import com.ecomart.security.JwtAuthenticationFilter;
import com.ecomart.security.JwtTokenProvider;
import com.ecomart.security.UserPrincipal;
import com.ecomart.service.ShippingService;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminShipmentController.class)
@AutoConfigureMockMvc(addFilters = false)
class AdminShipmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ShippingService shippingService;

    @MockBean
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private UserPrincipal adminPrincipal;
    private UsernamePasswordAuthenticationToken authToken;
    private ShipmentResponse shipmentResponse;

    @BeforeEach
    void setUp() {
        adminPrincipal = UserPrincipal.create(99L, "admin@ecomart.com", "pass", "ADMIN", true);
        authToken = new UsernamePasswordAuthenticationToken(adminPrincipal, null, adminPrincipal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authToken);

        shipmentResponse = ShipmentResponse.builder()
                .id(7001L)
                .orderId(1000L)
                .shipmentType(ShipmentType.DELIVERY)
                .provider(ShippingProvider.MOCK)
                .trackingCode("EM-TRACK-00001")
                .shippingFee(BigDecimal.ZERO)
                .status(ShipmentStatus.CREATED)
                .build();
    }

    @Test
    @DisplayName("POST /api/v1/admin/orders/{id}/shipments - tạo shipment trả về HTTP 201")
    void createShipment_Returns201() throws Exception {
        when(shippingService.createShipment(1000L)).thenReturn(shipmentResponse);

        mockMvc.perform(post("/api/v1/admin/orders/1000/shipments")
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("CREATED"));
    }

    @Test
    @DisplayName("PATCH /api/v1/admin/shipments/{id} - cập nhật shipment trả về HTTP 200")
    void updateShipment_Returns200() throws Exception {
        shipmentResponse.setTrackingCode("EM-TRACK-UPDATED");
        when(shippingService.updateShipment(eq(7001L), any())).thenReturn(shipmentResponse);

        mockMvc.perform(patch("/api/v1/admin/shipments/7001")
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("trackingCode", "EM-TRACK-UPDATED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trackingCode").value("EM-TRACK-UPDATED"));
    }

    @Test
    @DisplayName("POST /api/v1/admin/shipments/{id}/ship - bàn giao vận chuyển trả về HTTP 200")
    void ship_Returns200() throws Exception {
        shipmentResponse.setStatus(ShipmentStatus.SHIPPED);
        when(shippingService.ship(eq(7001L), any())).thenReturn(shipmentResponse);

        mockMvc.perform(post("/api/v1/admin/shipments/7001/ship")
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("trackingCode", "EM-TRACK-00001"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SHIPPED"));
    }

    @Test
    @DisplayName("POST /api/v1/admin/shipments/{id}/deliver - xác nhận giao trả về HTTP 200")
    void deliver_Returns200() throws Exception {
        shipmentResponse.setStatus(ShipmentStatus.DELIVERED);
        when(shippingService.deliver(7001L)).thenReturn(shipmentResponse);

        mockMvc.perform(post("/api/v1/admin/shipments/7001/deliver")
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DELIVERED"));
    }

    @Test
    @DisplayName("POST /api/v1/admin/shipments/{id}/delivery-failed - ghi nhận thất bại trả về HTTP 200")
    void markDeliveryFailed_Returns200() throws Exception {
        shipmentResponse.setStatus(ShipmentStatus.DELIVERY_FAILED);
        when(shippingService.markDeliveryFailed(7001L)).thenReturn(shipmentResponse);

        mockMvc.perform(post("/api/v1/admin/shipments/7001/delivery-failed")
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DELIVERY_FAILED"));
    }

    @Test
    @DisplayName("POST /api/v1/admin/shipments/{id}/retry - giao lại trả về HTTP 200")
    void retry_Returns200() throws Exception {
        shipmentResponse.setStatus(ShipmentStatus.SHIPPED);
        when(shippingService.retry(eq(7001L), any())).thenReturn(shipmentResponse);

        mockMvc.perform(post("/api/v1/admin/shipments/7001/retry")
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SHIPPED"));
    }
}