package com.example.fireview.domain.cart.controller;

import com.example.fireview.domain.cart.dto.CartSummaryResponse;
import com.example.fireview.domain.cart.service.CartService;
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
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 장바구니 여러 개 삭제 경로의 검증과 응답을 확인한다. 서비스는 목이다 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CartBulkDeleteEndpointsTest {

    private static final String EMAIL = "auth-test@fireview.com";

    @Autowired MockMvc mockMvc;
    @Autowired JwtTokenProvider jwtTokenProvider;

    @MockitoBean CartService cartService;

    private String bearerToken;

    @BeforeEach
    void setUp() {
        bearerToken = "Bearer " + jwtTokenProvider.generateToken(User.builder()
                .id(1L).email(EMAIL).nickname("인증테스트").role(Role.USER).provider(OAuthProvider.LOCAL)
                .createdAt(LocalDateTime.now()).build());
    }

    private ResultActions bulkDelete(String body) throws Exception {
        return mockMvc.perform(post("/api/cart/bulk-delete").header(HttpHeaders.AUTHORIZATION, bearerToken)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void 고른_상품을_빼고_남은_장바구니를_돌려준다() throws Exception {
        when(cartService.removeFromCart(EMAIL, List.of(1L, 3L))).thenReturn(CartSummaryResponse.of(List.of()));

        bulkDelete("""
                { "productIds": [1, 3] }
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalCount").value(0));
    }

    @Test
    void 빈_목록은_400이고_서비스를_부르지_않는다() throws Exception {
        bulkDelete("""
                { "productIds": [] }
                """)
                .andExpect(status().isBadRequest());

        verifyNoInteractions(cartService);
    }

    @Test
    void 본문이_없으면_400이다() throws Exception {
        bulkDelete("{}").andExpect(status().isBadRequest());

        verifyNoInteractions(cartService);
    }
}
