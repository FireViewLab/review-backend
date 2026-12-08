package com.example.fireview.domain.user.dto;

/**
 * 마이페이지 이용 통계 응답 DTO. 상단바 뱃지(찜·장바구니·안 읽은 알림)도 이 응답 하나로 그린다.
 *
 * @param cartCount    장바구니에 담긴 상품 종류 수
 * @param cartQuantity 장바구니에 담긴 수량 합계
 */
public record UserStatsResponse(
        long wishlistCount,
        long feedbackCount,
        long reportCount,
        long unreadNotificationCount,
        long cartCount,
        long cartQuantity
) {}
