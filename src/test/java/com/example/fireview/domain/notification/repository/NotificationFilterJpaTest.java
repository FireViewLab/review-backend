package com.example.fireview.domain.notification.repository;

import com.example.fireview.domain.notification.entity.Notification;
import com.example.fireview.domain.notification.entity.NotificationCategory;
import com.example.fireview.domain.notification.entity.NotificationType;
import com.example.fireview.domain.user.entity.OAuthProvider;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.util.EnumSet;

import static org.assertj.core.api.Assertions.assertThat;

/** 알림 목록 필터가 분류·안 읽음 조건과 수신자를 함께 지키는지 확인한다 */
@DataJpaTest
@ActiveProfiles("test")
class NotificationFilterJpaTest {

    @Autowired NotificationRepository notifications;
    @Autowired UserRepository users;

    private User me;

    private User user(String email) {
        return users.save(User.builder().email(email).nickname(email).provider(OAuthProvider.LOCAL).build());
    }

    private void notify(User receiver, NotificationType type, boolean read) {
        notifications.save(Notification.builder().receiver(receiver).type(type)
                .title(type.name()).message("본문").isRead(read).build());
    }

    @BeforeEach
    void setUp() {
        me = user("me@test.com");
        User other = user("other@test.com");
        notify(me, NotificationType.REPORT_RECEIVED, true);
        notify(me, NotificationType.REPORT_ACCEPTED, false);
        notify(me, NotificationType.ANALYSIS_COMPLETE, false);
        notify(me, NotificationType.SYSTEM, true);
        notify(other, NotificationType.REPORT_REJECTED, false);
    }

    private Page<Notification> find(java.util.Set<NotificationType> types, boolean unreadOnly) {
        return notifications.findFiltered(me.getId(), types, unreadOnly, PageRequest.of(0, 20));
    }

    @Test
    void 분류를_고르면_그_분류의_내_알림만_나온다() {
        Page<Notification> page = find(NotificationCategory.REPORT.types(), false);

        assertThat(page.getContent()).extracting(Notification::getType)
                .containsExactlyInAnyOrder(NotificationType.REPORT_RECEIVED, NotificationType.REPORT_ACCEPTED);
        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    @Test
    void 안_읽은_것만_고르면_읽은_알림은_빠진다() {
        Page<Notification> page = find(EnumSet.allOf(NotificationType.class), true);

        assertThat(page.getContent()).extracting(Notification::getType)
                .containsExactlyInAnyOrder(NotificationType.REPORT_ACCEPTED, NotificationType.ANALYSIS_COMPLETE);
    }

    @Test
    void 분류와_안_읽음을_함께_걸_수_있다() {
        Page<Notification> page = find(NotificationCategory.REPORT.types(), true);

        assertThat(page.getContent()).extracting(Notification::getType)
                .containsExactly(NotificationType.REPORT_ACCEPTED);
    }

    @Test
    void 조건이_없으면_내_알림이_모두_나온다() {
        assertThat(find(EnumSet.allOf(NotificationType.class), false).getTotalElements()).isEqualTo(4);
    }
}
