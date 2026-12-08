package com.example.fireview.domain.user.dto;

import jakarta.validation.constraints.NotNull;

/**
 * @param enabled true 면 서비스 알림을 모두 켜고(마케팅은 그대로), false 면 마케팅까지 모두 끈다
 */
public record NotificationToggleRequest(
        @NotNull(message = "켤지 끌지 골라주세요.")
        Boolean enabled
) {}
