package com.ecomart.controller;

import com.ecomart.dto.request.CreateReturnRequest;
import com.ecomart.dto.response.ReturnResponse;
import com.ecomart.entity.enums.ReturnReason;
import com.ecomart.entity.enums.ReturnRequestStatus;
import com.ecomart.security.JwtAuthenticationFilter;
import com.ecomart.security.JwtTokenProvider;
import com.ecomart.security.UserPrincipal;
import com.ecomart.service.ReturnService;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReturnController.class)
@AutoConfigureMockMvc(addFilters = false)
class ReturnControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ReturnService returnService;

    @MockBean
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private UserPrincipal customerPrincipal;
    private UsernamePasswordAuthenticationToken authToken;
    private ReturnResponse returnResponse;

    @BeforeEach
    void setUp() {
        customerPrincipal = UserPrincipal.create(1L, "customer@ecomart.com", "pass", "CUSTOMER", true);
        authToken = new UsernamePasswordAuthenticationToken(
                customerPrincipal, null, customerPrincipal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authToken);

        returnResponse = ReturnResponse.builder()
                .id(300L)
                .orderId(1000L)
                .orderCode("EM-20260901-0001")
                .orderItemId(200L)
                .productName("Bình giữ nhiệt Eco")
                .requestedQuantity(1)
                .reason(ReturnReason.DAMAGED)
                .status(ReturnRequestStatus.REQUESTED)
                .requestedAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("POST /api/v1/orders/{id}/returns - tạo return trả về HTTP 201")
    void createReturn_Returns201() throws Exception {
        when(returnService.createReturn(eq(1L), eq(1000L), any(CreateReturnRequest.class)))
                .thenReturn(returnResponse);

        mockMvc.perform(post("/api/v1/orders/1000/returns")
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateReturnRequest(
                                200L, 1, ReturnReason.DAMAGED, "Hàng bị móp",
                                List.of("key-1")))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("REQUESTED"))
                .andExpect(jsonPath("$.data.orderId").value(1000));
    }

    @Test
    @DisplayName("POST tạo return với evidence rỗng bị 400 do validation")
    void createReturn_Returns400_WhenNoEvidence() throws Exception {
        mockMvc.perform(post("/api/v1/orders/1000/returns")
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateReturnRequest(
                                200L, 1, ReturnReason.DAMAGED, "Mô tả", List.of()))))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /api/v1/orders/{id}/returns - list return của đơn")
    void getOrderReturns_Returns200() throws Exception {
        when(returnService.getOrderReturns(1L, 1000L)).thenReturn(List.of(returnResponse));

        mockMvc.perform(get("/api/v1/orders/1000/returns")
                        .with(authentication(authToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(300L));
    }

    @Test
    @DisplayName("GET /api/v1/returns/{id} - chi tiết request của customer")
    void getReturnDetail_Returns200() throws Exception {
        when(returnService.getReturnDetail(1L, 300L)).thenReturn(returnResponse);

        mockMvc.perform(get("/api/v1/returns/300")
                        .with(authentication(authToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.productName").value("Bình giữ nhiệt Eco"));
    }

    @Test
    @DisplayName("POST /api/v1/returns/{id}/mark-returning - xác nhận gửi hàng trả")
    void markReturning_Returns200() throws Exception {
        returnResponse.setStatus(ReturnRequestStatus.RETURNING);
        when(returnService.markReturning(eq(1L), eq(300L), any()))
                .thenReturn(returnResponse);

        mockMvc.perform(post("/api/v1/returns/300/mark-returning")
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"returnTrackingCode\":\"EM-RETURN-001\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RETURNING"));
    }
}