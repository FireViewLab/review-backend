package com.example.fireview.domain.wishlist.controller;

import com.example.fireview.domain.user.entity.OAuthProvider;
import com.example.fireview.domain.user.entity.Role;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.wishlist.dto.WishlistSort;
import com.example.fireview.domain.wishlist.service.WishlistService;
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

import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 찜 목록 정렬 파라미터가 서비스까지 가고, 없는 정렬은 400 인지 확인한다 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WishlistSortEndpointsTest {

    private static final String EMAIL = "auth-test@fireview.com";

    @Autowired MockMvc mockMvc;
    @Autowired JwtTokenProvider jwtTokenProvider;

    @MockitoBean WishlistService wishlistService;

    private String bearerToken;

    @BeforeEach
    void setUp() {
        bearerToken = "Bearer " + jwtTokenProvider.generateToken(User.builder()
                .id(1L).email(EMAIL).nickname("인증테스트").role(Role.USER).provider(OAuthProvider.LOCAL)
                .createdAt(LocalDateTime.now()).build());
    }

    @Test
    void 정렬_없이_부르면_null로_넘겨_기본_정렬을_쓴다() throws Exception {
        mockMvc.perform(get("/api/wishlist").header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk());

        verify(wishlistService).getWishlist(eq(EMAIL), isNull());
    }

    @Test
    void 정렬을_넘긴다() throws Exception {
        mockMvc.perform(get("/api/wishlist").header(HttpHeaders.AUTHORIZATION, bearerToken)
                        .param("sort", "PRICE_DESC"))
                .andExpect(status().isOk());

        verify(wishlistService).getWishlist(EMAIL, WishlistSort.PRICE_DESC);
    }

    @Test
    void 없는_정렬은_400이다() throws Exception {
        mockMvc.perform(get("/api/wishlist").header(HttpHeaders.AUTHORIZATION, bearerToken)
                        .param("sort", "POPULAR"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(wishlistService);
    }
}
