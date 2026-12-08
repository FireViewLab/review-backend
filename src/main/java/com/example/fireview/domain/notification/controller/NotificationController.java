package com.example.fireview.domain.notification.controller;

import com.example.fireview.domain.notification.dto.response.NotificationResponse;
import com.example.fireview.domain.notification.dto.response.UnreadCountResponse;
import com.example.fireview.domain.notification.entity.NotificationCategory;
import com.example.fireview.domain.notification.service.NotificationService;
import com.example.fireview.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@Tag(name = "알림", description = "알림 조회, 읽음 처리, 삭제")
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    /**
     * 내 알림 목록 조회. 분류(category)와 안 읽음(unreadOnly)으로 거를 수 있다
     * GET /api/notifications/me?page=0&size=20&category=REPORT&unreadOnly=true
     */
    @GetMapping("/me")
    public ApiResponse<Page<NotificationResponse>> getMyNotifications(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) NotificationCategory category,
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @PageableDefault(size = 20) Pageable pageable) {
        return ApiResponse.success(
                notificationService.getMyNotifications(jwt.getSubject(), category, unreadOnly, pageable));
    }

    /**
     * 읽지 않은 알림 수 조회 (상단바 뱃지)
     * GET /api/notifications/me/unread-count
     */
    @GetMapping("/me/unread-count")
    public ApiResponse<UnreadCountResponse> getUnreadCount(
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success(
                notificationService.getUnreadCount(jwt.getSubject()));
    }

    /**
     * 단건 읽음 처리
     * PATCH /api/notifications/{notificationId}/read
     */
    @PatchMapping("/{notificationId}/read")
    public ApiResponse<Void> markAsRead(
            @PathVariable Long notificationId,
            @AuthenticationPrincipal Jwt jwt) {
        notificationService.markAsRead(notificationId, jwt.getSubject());
        return ApiResponse.ok("알림을 읽음 처리했습니다.");
    }

    /**
     * 전체 읽음 처리
     * PATCH /api/notifications/me/read-all
     */
    @PatchMapping("/me/read-all")
    public ApiResponse<Void> markAllAsRead(
            @AuthenticationPrincipal Jwt jwt) {
        notificationService.markAllAsRead(jwt.getSubject());
        return ApiResponse.ok("모든 알림을 읽음 처리했습니다.");
    }

    /**
     * 단건 삭제
     * DELETE /api/notifications/{notificationId}
     */
    @DeleteMapping("/{notificationId}")
    public ApiResponse<Void> deleteNotification(
            @PathVariable Long notificationId,
            @AuthenticationPrincipal Jwt jwt) {
        notificationService.deleteNotification(notificationId, jwt.getSubject());
        return ApiResponse.ok("알림을 삭제했습니다.");
    }

    /**
     * 읽은 알림 일괄 삭제. 안 읽은 알림은 남긴다
     * DELETE /api/notifications/me/read
     */
    @DeleteMapping("/me/read")
    public ApiResponse<Void> deleteReadNotifications(
            @AuthenticationPrincipal Jwt jwt) {
        int deleted = notificationService.deleteReadNotifications(jwt.getSubject());
        return ApiResponse.ok("읽은 알림 " + deleted + "개를 삭제했습니다.");
    }
}
