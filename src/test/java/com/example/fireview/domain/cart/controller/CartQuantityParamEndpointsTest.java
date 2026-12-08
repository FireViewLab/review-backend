package com.example.fireview.domain.cart.controller;

import com.example.fireview.domain.cart.service.CartService;
import com.example.fireview.domain.user.entity.OAuthProvider;
import com.example.fireview.domain.user.entity.Role;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.global.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 범위를 벗어난 수량은 서비스까지 가기 전에 공통 오류 형식의 400 으로 막는다 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CartQuantityParamEndpointsTest {

    @Autowired MockMvc mockMvc;
    @Autowired JwtTokenProvider jwtTokenProvider;

    @MockitoBean CartService cartService;

    private String bearerToken;

    @BeforeEach
    void setUp() {
        bearerToken = "Bearer " + jwtTokenProvider.generateToken(User.builder()
                .id(1L).email("auth-test@fireview.com").nickname("인증테스트").role(Role.USER)
                .provider(OAuthProvider.LOCAL).createdAt(LocalDateTime.now()).build());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-5", "100"})
    void 담기_수량이_범위를_벗어나면_400(String quantity) throws Exception {
        mockMvc.perform(post("/api/cart/1").param("quantity", quantity).header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value("INVALID_INPUT"));

        verifyNoInteractions(cartService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "100"})
    void 수량_변경이_범위를_벗어나면_400(String quantity) throws Exception {
        mockMvc.perform(put("/api/cart/1").param("quantity", quantity).header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_INPUT"));

        verifyNoInteractions(cartService);
    }
}
