package com.example.fireview.domain.notification.controller;

import com.example.fireview.domain.notification.service.NotificationService;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 알림 삭제 경로를 실제 필터 체인으로 검증한다. 서비스는 목이다 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationDeleteEndpointsTest {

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
    }

    @Test
    void 토큰_없이_지우면_401() throws Exception {
        mockMvc.perform(delete("/api/notifications/10"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/notifications/me/read"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(notificationService);
    }

    @Test
    void 단건_삭제는_토큰의_사용자로_지운다() throws Exception {
        mockMvc.perform(delete("/api/notifications/10").header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(notificationService).deleteNotification(10L, EMAIL);
    }

    @Test
    void 없는_알림을_지우면_404() throws Exception {
        doThrow(new CustomException(ErrorCode.NOTIFICATION_NOT_FOUND))
                .when(notificationService).deleteNotification(anyLong(), anyString());

        mockMvc.perform(delete("/api/notifications/99").header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("NOTIFICATION_NOT_FOUND"));
    }

    @Test
    void 읽은_알림_일괄_삭제는_me_read_경로로_가고_지운_개수를_알려준다() throws Exception {
        when(notificationService.deleteReadNotifications(EMAIL)).thenReturn(3);

        mockMvc.perform(delete("/api/notifications/me/read").header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("읽은 알림 3개를 삭제했습니다."));
    }
}
