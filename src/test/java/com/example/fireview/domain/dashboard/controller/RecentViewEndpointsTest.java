package com.example.fireview.domain.dashboard.controller;

import com.example.fireview.domain.dashboard.service.DashboardService;
import com.example.fireview.domain.user.entity.OAuthProvider;
import com.example.fireview.domain.user.entity.Role;
import com.example.fireview.domain.user.entity.User;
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

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 최근 본 상품 삭제는 로그인이 필요하고, 대시보드 조회는 그대로 공개인지 확인한다.
 * 대시보드 경로 전체가 permitAll 이라 규칙 순서가 바뀌면 토큰 없는 삭제가 컨트롤러까지 들어온다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RecentViewEndpointsTest {

    private static final String EMAIL = "auth-test@fireview.com";

    @Autowired MockMvc mockMvc;
    @Autowired JwtTokenProvider jwtTokenProvider;

    @MockitoBean DashboardService dashboardService;

    private String bearerToken;

    @BeforeEach
    void setUp() {
        bearerToken = "Bearer " + jwtTokenProvider.generateToken(User.builder()
                .id(1L).email(EMAIL).nickname("인증테스트").role(Role.USER).provider(OAuthProvider.LOCAL)
                .createdAt(LocalDateTime.now()).build());
    }

    @Test
    void 토큰_없이_지우면_401이고_서비스를_부르지_않는다() throws Exception {
        mockMvc.perform(delete("/api/dashboard/recent-views/1")).andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/dashboard/recent-views")).andExpect(status().isUnauthorized());

        verifyNoInteractions(dashboardService);
    }

    @Test
    void 대시보드_조회는_토큰_없이도_열려_있다() throws Exception {
        mockMvc.perform(get("/api/dashboard")).andExpect(status().isOk());

        verify(dashboardService).getPublicDashboard();
    }

    @Test
    void 한_상품_삭제는_토큰의_사용자로_지운다() throws Exception {
        mockMvc.perform(delete("/api/dashboard/recent-views/7").header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(dashboardService).removeRecentView(EMAIL, 7L);
    }

    @Test
    void 전체_비우기는_토큰의_사용자로_지운다() throws Exception {
        mockMvc.perform(delete("/api/dashboard/recent-views").header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk());

        verify(dashboardService).clearRecentViews(EMAIL);
    }
}
