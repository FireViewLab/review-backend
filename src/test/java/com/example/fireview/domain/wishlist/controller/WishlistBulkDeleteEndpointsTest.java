package com.example.fireview.domain.wishlist.controller;

import com.example.fireview.domain.user.entity.OAuthProvider;
import com.example.fireview.domain.user.entity.Role;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.wishlist.service.WishlistService;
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
import java.util.stream.Collectors;
import java.util.stream.LongStream;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 찜 여러 개 삭제·전체 비우기 경로를 실제 필터 체인과 검증으로 확인한다. 서비스는 목이다 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WishlistBulkDeleteEndpointsTest {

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

    private ResultActions bulkDelete(String body) throws Exception {
        return mockMvc.perform(post("/api/wishlist/bulk-delete").header(HttpHeaders.AUTHORIZATION, bearerToken)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void 고른_상품을_지우고_지운_수를_돌려준다() throws Exception {
        when(wishlistService.removeWishlists(EMAIL, List.of(3L, 5L))).thenReturn(2);

        bulkDelete("""
                { "productIds": [3, 5] }
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(2));
    }

    @Test
    void 빈_목록은_400이고_서비스를_부르지_않는다() throws Exception {
        bulkDelete("""
                { "productIds": [] }
                """)
                .andExpect(status().isBadRequest());

        verifyNoInteractions(wishlistService);
    }

    @Test
    void 백_개를_넘으면_400이다() throws Exception {
        String ids = LongStream.rangeClosed(1, 101).mapToObj(Long::toString).collect(Collectors.joining(","));

        bulkDelete("{ \"productIds\": [" + ids + "] }")
                .andExpect(status().isBadRequest());

        verifyNoInteractions(wishlistService);
    }

    @Test
    void null_번호가_섞이면_400이다() throws Exception {
        bulkDelete("""
                { "productIds": [3, null] }
                """)
                .andExpect(status().isBadRequest());

        verifyNoInteractions(wishlistService);
    }

    @Test
    void 전체_비우기는_지운_수를_돌려준다() throws Exception {
        when(wishlistService.clearWishlist(EMAIL)).thenReturn(4);

        mockMvc.perform(delete("/api/wishlist").header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(4));

        verify(wishlistService).clearWishlist(EMAIL);
    }
}
