package com.example.fireview.domain.user.controller;

import com.example.fireview.domain.user.dto.UserSettingResponse;
import com.example.fireview.domain.user.entity.OAuthProvider;
import com.example.fireview.domain.user.entity.Role;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.service.UserSettingService;
import com.example.fireview.global.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 알림 일괄 설정 경로의 인증·검증·응답을 확인한다. 서비스는 목이다 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationToggleEndpointsTest {

    private static final String EMAIL = "auth-test@fireview.com";
    private static final String URL = "/api/users/me/settings/notifications";

    @Autowired MockMvc mockMvc;
    @Autowired JwtTokenProvider jwtTokenProvider;

    @MockitoBean UserSettingService userSettingService;

    private String bearerToken;

    @BeforeEach
    void setUp() {
        bearerToken = "Bearer " + jwtTokenProvider.generateToken(User.builder()
                .id(1L).email(EMAIL).nickname("인증테스트").role(Role.USER).provider(OAuthProvider.LOCAL)
                .createdAt(LocalDateTime.now()).build());
    }

    private ResultActions toggle(String body, boolean withToken) throws Exception {
        var req = put(URL).contentType(MediaType.APPLICATION_JSON).content(body);
        if (withToken) req = req.header(HttpHeaders.AUTHORIZATION, bearerToken);
        return mockMvc.perform(req);
    }

    @Test
    void 모두_끄면_바뀐_설정과_안내를_돌려준다() throws Exception {
        when(userSettingService.setAllNotifications(EMAIL, false)).thenReturn(UserSettingResponse.defaults());

        toggle("""
                { "enabled": false }
                """, true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("알림을 모두 껐습니다."));
    }

    @Test
    void enabled가_없으면_400이다() throws Exception {
        toggle("{}", true).andExpect(status().isBadRequest());

        verifyNoInteractions(userSettingService);
    }

    @Test
    void 토큰이_없으면_401이다() throws Exception {
        toggle("""
                { "enabled": true }
                """, false)
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userSettingService);
    }
}
