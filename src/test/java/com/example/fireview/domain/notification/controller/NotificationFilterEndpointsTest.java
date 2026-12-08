package com.example.fireview.domain.notification.controller;

import com.example.fireview.domain.notification.entity.NotificationCategory;
import com.example.fireview.domain.notification.service.NotificationService;
import com.example.fireview.domain.user.entity.OAuthProvider;
import com.example.fireview.domain.user.entity.Role;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.global.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 알림 목록 필터 파라미터가 서비스까지 그대로 가는지, 잘못된 분류는 400 인지 확인한다 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationFilterEndpointsTest {

    private static final String EMAIL = "auth-test@fireview.com";

    @Autowired MockMvc mockMvc;
    @Autowired JwtTokenProvider jwtTokenProvider;

    @MockitoBean NotificationService notificationService;

    private String bearerToken;

    @BeforeEach
    void setUp() {
        bearerToken = "Bearer " + jwtTokenProvider.generateToken(User.builder()
                .id(1L).email(EMAIL).nickname("인증테스트").role(Role.USER).provider(OAuthProvider.LOCAL)
                .createdAt(LocalDateTime.now()).build());
        when(notificationService.getMyNotifications(eq(EMAIL), any(), anyBoolean(), any())).thenReturn(Page.empty());
    }

    @Test
    void 파라미터가_없으면_모든_분류와_읽은_알림까지_조회한다() throws Exception {
        mockMvc.perform(get("/api/notifications/me").header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk());

        verify(notificationService).getMyNotifications(eq(EMAIL), isNull(), eq(false), any());
    }

    @Test
    void 분류와_안_읽음을_넘긴다() throws Exception {
        mockMvc.perform(get("/api/notifications/me").header(HttpHeaders.AUTHORIZATION, bearerToken)
                        .param("category", "REPORT").param("unreadOnly", "true"))
                .andExpect(status().isOk());

        verify(notificationService).getMyNotifications(eq(EMAIL), eq(NotificationCategory.REPORT), eq(true), any());
    }

    @Test
    void 없는_분류는_400이고_서비스를_부르지_않는다() throws Exception {
        org.mockito.Mockito.clearInvocations(notificationService);

        mockMvc.perform(get("/api/notifications/me").header(HttpHeaders.AUTHORIZATION, bearerToken)
                        .param("category", "PROMOTION"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        verifyNoInteractions(notificationService);
    }
}
