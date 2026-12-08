package com.example.fireview.domain.searchhistory.controller;

import com.example.fireview.domain.searchhistory.dto.SearchHistoryResponse;
import com.example.fireview.domain.searchhistory.service.SearchHistoryService;
import com.example.fireview.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 내 최근 검색어. 검색할 때 서버가 남기므로 추가 API 는 없다 */
@Tag(name = "최근 검색어", description = "로그인 사용자의 최근 검색어 조회·삭제")
@RestController
@RequestMapping("/api/search-history")
@RequiredArgsConstructor
public class SearchHistoryController {

    private final SearchHistoryService searchHistoryService;

    /**
     * 최근 검색어 (최신순 10개)
     * GET /api/search-history
     */
    @GetMapping
    public ApiResponse<List<SearchHistoryResponse>> getRecent(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success(searchHistoryService.getRecent(jwt.getSubject()));
    }

    /**
     * 한 줄 삭제. 남의 기록이나 없는 기록은 404
     * DELETE /api/search-history/{id}
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        searchHistoryService.delete(jwt.getSubject(), id);
        return ApiResponse.ok("검색 기록을 삭제했습니다.");
    }

    /**
     * 전체 비우기. 지운 수를 data 로 준다
     * DELETE /api/search-history
     */
    @DeleteMapping
    public ApiResponse<Integer> clear(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("검색 기록을 모두 삭제했습니다.", searchHistoryService.clear(jwt.getSubject()));
    }
}
