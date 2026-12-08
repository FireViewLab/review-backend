package com.example.fireview.domain.dashboard.controller;

import com.example.fireview.domain.dashboard.dto.DashboardResponse;
import com.example.fireview.domain.dashboard.service.DashboardService;
import com.example.fireview.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "대시보드", description = "추천·최근·위험 상품, 최근 본 상품 삭제 (Data 서버 이관 예정)")
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    public ApiResponse<DashboardResponse> getDashboard(@AuthenticationPrincipal Jwt jwt) {
        // jwt == null → 비회원: 개인화 없는 공개 대시보드 반환
        // jwt != null → 로그인 사용자: 온보딩 카테고리 기반 개인화 대시보드 반환
        if (jwt == null) {
            return ApiResponse.success(dashboardService.getPublicDashboard());
        }
        return ApiResponse.success(dashboardService.getDashboard(jwt.getSubject()));
    }

    /** 최근 본 상품에서 한 상품을 뺀다. 본 적 없는 상품이어도 200 이다 */
    @DeleteMapping("/recent-views/{productId}")
    public ApiResponse<Void> removeRecentView(
            @PathVariable Long productId,
            @AuthenticationPrincipal Jwt jwt) {
        dashboardService.removeRecentView(jwt.getSubject(), productId);
        return ApiResponse.ok("최근 본 상품에서 삭제했습니다.");
    }

    /** 최근 본 상품을 모두 비운다 */
    @DeleteMapping("/recent-views")
    public ApiResponse<Void> clearRecentViews(@AuthenticationPrincipal Jwt jwt) {
        dashboardService.clearRecentViews(jwt.getSubject());
        return ApiResponse.ok("최근 본 상품을 모두 삭제했습니다.");
    }

    @GetMapping("/keywords")
    public ApiResponse<List<String>> getPopularKeywords() {
        return ApiResponse.success(dashboardService.getPopularKeywords());
    }
}