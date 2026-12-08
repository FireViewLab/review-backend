package com.example.fireview.domain.report.controller;

import com.example.fireview.domain.report.service.ReportService;
import com.example.fireview.domain.user.entity.OAuthProvider;
import com.example.fireview.domain.user.entity.Role;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.global.exception.CustomException;
import com.example.fireview.global.exception.ErrorCode;
import com.example.fireview.global.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 신고 취소 경로가 토큰의 사용자로 부르고 409·404 를 그대로 전달하는지 확인한다. 서비스는 목이다 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReportCancelEndpointsTest {

    private static final String EMAIL = "auth-test@fireview.com";

    @Autowired MockMvc mockMvc;
    @Autowired JwtTokenProvider jwtTokenProvider;

    @MockitoBean ReportService reportService;

    private String bearerToken;

    @BeforeEach
    void setUp() {
        bearerToken = "Bearer " + jwtTokenProvider.generateToken(User.builder()
                .id(1L).email(EMAIL).nickname("인증테스트").role(Role.USER).provider(OAuthProvider.LOCAL)
                .createdAt(LocalDateTime.now()).build());
    }

    @Test
    void 내_신고를_취소한다() throws Exception {
        mockMvc.perform(delete("/api/reports/me/7").header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(reportService).cancelMyReport(7L, EMAIL);
    }

    @Test
    void 검토가_시작된_신고는_409() throws Exception {
        doThrow(new CustomException(ErrorCode.REPORT_NOT_CANCELABLE))
                .when(reportService).cancelMyReport(anyLong(), anyString());

        mockMvc.perform(delete("/api/reports/me/7").header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("REPORT_NOT_CANCELABLE"));
    }

    @Test
    void 없는_신고는_404() throws Exception {
        doThrow(new CustomException(ErrorCode.REPORT_NOT_FOUND))
                .when(reportService).cancelMyReport(anyLong(), anyString());

        mockMvc.perform(delete("/api/reports/me/99").header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isNotFound());
    }
}
