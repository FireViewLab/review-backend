package com.example.fireview.domain.notification.dto;

import com.example.fireview.domain.notification.dto.response.NotificationResponse;
import com.example.fireview.domain.notification.entity.Notification;
import com.example.fireview.domain.notification.entity.NotificationCategory;
import com.example.fireview.domain.notification.entity.NotificationType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationResponseTest {

    @Test
    void 응답에_알림_유형의_분류가_실린다() {
        Notification n = Notification.builder().id(1L).type(NotificationType.REPORT_ACCEPTED)
                .title("제목").message("본문").build();

        NotificationResponse r = NotificationResponse.from(n);

        assertThat(r.category()).isEqualTo(NotificationCategory.REPORT);
        assertThat(r.typeDescription()).isEqualTo("신고 처리완료 - 인정");
    }
}
