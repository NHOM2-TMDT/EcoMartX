package com.ecomart.controller;

import com.ecomart.dto.request.RefundRequest;
import com.ecomart.dto.response.PageResponse;
import com.ecomart.dto.response.ReturnResponse;
import com.ecomart.entity.enums.RefundMethod;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminReturnController.class)
@AutoConfigureMockMvc(addFilters = false)
class AdminReturnControllerTest {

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

    private UserPrincipal adminPrincipal;
    private UsernamePasswordAuthenticationToken authToken;
    private ReturnResponse returnResponse;

    @BeforeEach
    void setUp() {
        adminPrincipal = UserPrincipal.create(99L, "admin@ecomart.com", "pass", "ADMIN", true);
        authToken = new UsernamePasswordAuthenticationToken(
                adminPrincipal, null, adminPrincipal.getAuthorities());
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
    @DisplayName("GET /api/v1/admin/returns - queue phân trang")
    void getAdminReturns_Returns200() throws Exception {
        PageResponse<ReturnResponse> page = PageResponse.<ReturnResponse>builder()
                .items(List.of(returnResponse))
                .pagination(PageResponse.Pagination.builder()
                        .page(1).pageSize(10).totalItems(1).totalPages(1).build())
                .build();
        when(returnService.getAdminReturns(1, 10, null, null)).thenReturn(page);

        mockMvc.perform(get("/api/v1/admin/returns")
                        .with(authentication(authToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].id").value(300L));
    }

    @Test
    @DisplayName("POST /api/v1/admin/returns/{id}/approve - duyệt return")
    void approve_Returns200() throws Exception {
        returnResponse.setStatus(ReturnRequestStatus.APPROVED);
        when(returnService.approve(300L, "Đồng ý")).thenReturn(returnResponse);

        mockMvc.perform(post("/api/v1/admin/returns/300/approve")
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decisionNote\":\"Đồng ý\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));
    }

    @Test
    @DisplayName("POST /api/v1/admin/returns/{id}/reject - từ chối return")
    void reject_Returns200() throws Exception {
        returnResponse.setStatus(ReturnRequestStatus.REJECTED);
        when(returnService.reject(300L, "Không hợp lệ")).thenReturn(returnResponse);

        mockMvc.perform(post("/api/v1/admin/returns/300/reject")
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decisionNote\":\"Không hợp lệ\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REJECTED"));
    }

    @Test
    @DisplayName("POST /api/v1/admin/returns/{id}/receive - kho nhận hàng")
    void receive_Returns200() throws Exception {
        returnResponse.setStatus(ReturnRequestStatus.RECEIVED);
        when(returnService.receive(300L)).thenReturn(returnResponse);

        mockMvc.perform(post("/api/v1/admin/returns/300/receive")
                        .with(authentication(authToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RECEIVED"));
    }

    @Test
    @DisplayName("POST /api/v1/admin/returns/{id}/refund - tạo/hoàn tất refund")
    void refund_Returns200() throws Exception {
        returnResponse.setStatus(ReturnRequestStatus.REFUNDED);
        when(returnService.createOrCompleteRefund(eq(300L), any(RefundRequest.class), eq(99L)))
                .thenReturn(returnResponse);

        mockMvc.perform(post("/api/v1/admin/returns/300/refund")
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RefundRequest(BigDecimal.valueOf(200000), RefundMethod.BANK_TRANSFER,
                                        "REF-001", "Ghi chú", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REFUNDED"));
    }

    @Test
    @DisplayName("POST refund với amount âm bị 400 do validation")
    void refund_Returns400_WhenInvalidAmount() throws Exception {
        mockMvc.perform(post("/api/v1/admin/returns/300/refund")
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RefundRequest(BigDecimal.valueOf(-1), RefundMethod.CASH,
                                        null, null, false))))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/v1/admin/returns/{id}/replace - thay thế hàng")
    void replace_Returns200() throws Exception {
        returnResponse.setStatus(ReturnRequestStatus.REPLACED);
        when(returnService.replace(300L)).thenReturn(returnResponse);

        mockMvc.perform(post("/api/v1/admin/returns/300/replace")
                        .with(authentication(authToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REPLACED"));
    }
}