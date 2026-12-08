package com.example.fireview.domain.chat.controller;

import com.example.fireview.domain.chat.service.ChatService;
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
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 대화 제목 변경 경로를 실제 필터 체인과 검증으로 확인한다. 서비스는 목이다 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ChatSessionRenameEndpointsTest {

    private static final String EMAIL = "auth-test@fireview.com";
    private static final String URL = "/api/chat/sessions/5";

    @Autowired MockMvc mockMvc;
    @Autowired JwtTokenProvider jwtTokenProvider;

    @MockitoBean ChatService chatService;

    private String bearerToken;

    @BeforeEach
    void setUp() {
        bearerToken = "Bearer " + jwtTokenProvider.generateToken(User.builder()
                .id(1L).email(EMAIL).nickname("인증테스트").role(Role.USER).provider(OAuthProvider.LOCAL)
                .createdAt(LocalDateTime.now()).build());
    }

    private org.springframework.test.web.servlet.ResultActions rename(String body) throws Exception {
        return mockMvc.perform(patch(URL).header(HttpHeaders.AUTHORIZATION, bearerToken)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void 제목을_바꾼다() throws Exception {
        rename("""
                { "title": "겨울 니트 비교" }
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(chatService).renameSession(EMAIL, 5L, "겨울 니트 비교");
    }

    @Test
    void 빈_제목은_400이고_서비스를_부르지_않는다() throws Exception {
        rename("""
                { "title": "   " }
                """)
                .andExpect(status().isBadRequest());

        verifyNoInteractions(chatService);
    }

    @Test
    void 백자를_넘는_제목은_400이다() throws Exception {
        rename("{ \"title\": \"" + "가".repeat(101) + "\" }")
                .andExpect(status().isBadRequest());

        verifyNoInteractions(chatService);
    }

    @Test
    void 남의_대화면_403() throws Exception {
        when(chatService.renameSession(anyString(), anyLong(), anyString()))
                .thenThrow(new CustomException(ErrorCode.CHAT_SESSION_FORBIDDEN));

        rename("""
                { "title": "바꾼 제목" }
                """)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("CHAT_SESSION_FORBIDDEN"));
    }
}
