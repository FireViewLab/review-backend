package com.example.fireview.domain.wishlist.controller;

import com.example.fireview.domain.user.entity.OAuthProvider;
import com.example.fireview.domain.user.entity.Role;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.wishlist.service.WishlistCartMoveService;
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

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 찜 ↔ 장바구니 옮기기 경로가 파라미터와 오류를 제대로 전달하는지 확인한다. 서비스는 목이다 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WishlistCartMoveEndpointsTest {

    private static final String EMAIL = "auth-test@fireview.com";

    @Autowired MockMvc mockMvc;
    @Autowired JwtTokenProvider jwtTokenProvider;

    @MockitoBean WishlistCartMoveService moveService;

    private String bearerToken;

    @BeforeEach
    void setUp() {
        bearerToken = "Bearer " + jwtTokenProvider.generateToken(User.builder()
                .id(1L).email(EMAIL).nickname("인증테스트").role(Role.USER).provider(OAuthProvider.LOCAL)
                .createdAt(LocalDateTime.now()).build());
    }

    @Test
    void 수량을_빼면_1개를_옮긴다() throws Exception {
        mockMvc.perform(post("/api/wishlist/10/to-cart").header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk());

        verify(moveService).moveToCart(EMAIL, 10L, 1);
    }

    @Test
    void 수량을_넘긴다() throws Exception {
        mockMvc.perform(post("/api/wishlist/10/to-cart").param("quantity", "3")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk());

        verify(moveService).moveToCart(EMAIL, 10L, 3);
    }

    @Test
    void 찜에_없는_상품을_옮기면_404() throws Exception {
        when(moveService.moveToCart(anyString(), anyLong(), anyInt()))
                .thenThrow(new CustomException(ErrorCode.WISHLIST_NOT_FOUND));

        mockMvc.perform(post("/api/wishlist/10/to-cart").header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("WISHLIST_NOT_FOUND"));
    }

    @Test
    void 장바구니에서_찜으로_옮긴다() throws Exception {
        mockMvc.perform(post("/api/cart/10/to-wishlist").header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk());

        verify(moveService).moveToWishlist(EMAIL, 10L);
    }

    @Test
    void 장바구니에_없는_상품을_옮기면_404() throws Exception {
        when(moveService.moveToWishlist(anyString(), anyLong()))
                .thenThrow(new CustomException(ErrorCode.CART_ITEM_NOT_FOUND));

        mockMvc.perform(post("/api/cart/10/to-wishlist").header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("CART_ITEM_NOT_FOUND"));
    }
}
