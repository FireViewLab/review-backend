package com.example.fireview.domain.searchhistory.controller;

import com.example.fireview.domain.search.dto.NaverSearchResponse;
import com.example.fireview.domain.search.service.NaverSearchService;
import com.example.fireview.domain.searchhistory.dto.SearchHistoryResponse;
import com.example.fireview.domain.searchhistory.service.SearchHistoryService;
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
import java.util.List;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 최근 검색어 API 를 실제 필터 체인으로 확인한다.
 * 검색(/api/search)은 공개 경로라, 토큰이 있을 때만 기록되는지도 여기서 본다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SearchHistoryEndpointsTest {

    private static final String EMAIL = "auth-test@fireview.com";

    @Autowired MockMvc mockMvc;
    @Autowired JwtTokenProvider jwtTokenProvider;

    @MockitoBean SearchHistoryService searchHistoryService;
    @MockitoBean NaverSearchService naverSearchService;

    private String bearerToken;

    @BeforeEach
    void setUp() {
        bearerToken = "Bearer " + jwtTokenProvider.generateToken(User.builder()
                .id(1L).email(EMAIL).nickname("인증테스트").role(Role.USER).provider(OAuthProvider.LOCAL)
                .createdAt(LocalDateTime.now()).build());
        when(naverSearchService.search(anyString(), anyInt())).thenReturn(mock(NaverSearchResponse.class));
    }

    @Test
    void 최근_검색어를_돌려준다() throws Exception {
        when(searchHistoryService.getRecent(EMAIL)).thenReturn(List.of(
                new SearchHistoryResponse(3L, "니트", LocalDateTime.of(2026, 12, 8, 9, 0))));

        mockMvc.perform(get("/api/search-history").header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].keyword").value("니트"));
    }

    @Test
    void 토큰_없이는_조회도_삭제도_401이다() throws Exception {
        mockMvc.perform(get("/api/search-history")).andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/search-history/3")).andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/search-history")).andExpect(status().isUnauthorized());

        verifyNoInteractions(searchHistoryService);
    }

    @Test
    void 없는_기록을_지우면_404다() throws Exception {
        doThrow(new CustomException(ErrorCode.SEARCH_HISTORY_NOT_FOUND))
                .when(searchHistoryService).delete(anyString(), anyLong());

        mockMvc.perform(delete("/api/search-history/99").header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("SEARCH_HISTORY_NOT_FOUND"));
    }

    @Test
    void 전체_비우기는_지운_수를_돌려준다() throws Exception {
        when(searchHistoryService.clear(EMAIL)).thenReturn(4);

        mockMvc.perform(delete("/api/search-history").header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(4));
    }

    @Test
    void 로그인하고_검색하면_최근_검색어에_남는다() throws Exception {
        mockMvc.perform(get("/api/search").param("keyword", "니트").header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk());

        verify(searchHistoryService).record(EMAIL, "니트");
    }

    @Test
    void 비로그인_검색은_남기지_않는다() throws Exception {
        mockMvc.perform(get("/api/search").param("keyword", "니트")).andExpect(status().isOk());

        verifyNoInteractions(searchHistoryService);
    }

    @Test
    void 기록이_실패해도_검색은_200이다() throws Exception {
        doThrow(new IllegalStateException("db down")).when(searchHistoryService).record(anyString(), anyString());

        mockMvc.perform(get("/api/search").param("keyword", "니트").header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk());
    }
}
