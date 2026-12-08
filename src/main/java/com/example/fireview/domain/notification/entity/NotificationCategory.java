package com.example.fireview.domain.notification.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 알림 목록 탭에 쓰는 분류. 알림 유형 여러 개를 하나로 묶는다.
 * 유형마다 분류는 {@link NotificationType#getCategory()} 가 정한다.
 */
@Getter
@RequiredArgsConstructor
public enum NotificationCategory {

    REPORT("신고"),
    ANALYSIS_FEEDBACK("분석 피드백"),
    ANALYSIS("AI 분석"),
    RISKY_PRODUCT("위험 상품"),
    SYSTEM("시스템");

    private final String description;

    /** 이 분류에 속한 알림 유형 */
    public Set<NotificationType> types() {
        return Arrays.stream(NotificationType.values())
                .filter(t -> t.getCategory() == this)
                .collect(Collectors.toUnmodifiableSet());
    }
}
