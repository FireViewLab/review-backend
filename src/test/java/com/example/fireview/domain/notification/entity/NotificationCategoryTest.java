package com.example.fireview.domain.notification.entity;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationCategoryTest {

    @Test
    void 모든_알림_유형은_분류가_하나씩_있다() {
        assertThat(NotificationType.values()).allSatisfy(t -> assertThat(t.getCategory()).isNotNull());
    }

    @Test
    void 분류를_모두_합치면_알림_유형이_빠짐없이_한_번씩_나온다() {
        Set<NotificationType> union = new HashSet<>();
        int total = 0;
        for (NotificationCategory c : NotificationCategory.values()) {
            union.addAll(c.types());
            total += c.types().size();
        }

        assertThat(union).containsExactlyInAnyOrder(NotificationType.values());
        assertThat(total).isEqualTo(NotificationType.values().length);
    }

    @Test
    void 신고와_분석_피드백은_다른_탭이다() {
        assertThat(NotificationCategory.REPORT.types()).containsExactlyInAnyOrder(
                NotificationType.REPORT_RECEIVED, NotificationType.REPORT_UNDER_REVIEW,
                NotificationType.REPORT_ACCEPTED, NotificationType.REPORT_REJECTED);
        assertThat(NotificationCategory.ANALYSIS.types()).containsExactlyInAnyOrder(
                NotificationType.ANALYSIS_COMPLETE, NotificationType.ANALYSIS_FAILED);
    }

    @Test
    void 분류는_비어_있지_않다() {
        assertThat(Arrays.stream(NotificationCategory.values())).allSatisfy(c -> assertThat(c.types()).isNotEmpty());
    }
}
